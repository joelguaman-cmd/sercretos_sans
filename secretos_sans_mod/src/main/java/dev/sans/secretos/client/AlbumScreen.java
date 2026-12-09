package dev.sans.secretos.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

/** Pantalla del album: categorias a la izquierda, tarjetas de personajes a la derecha, detalle abajo. */
public class AlbumScreen extends Screen {
    private static final int SIDE_W = 122;
    private static final int HEADER_H = 34;
    private static final int DETAIL_H = 66;
    private static final int CARD_H = 30;
    private static final int GAP = 6;
    private static final int CARD_MIN_W = 96;

    private final Set<String> vistos;
    private final Set<String> contados;
    private final AlbumCatalog catalog;

    private int catSel = 0;
    private String entrySel = null;
    private double scroll = 0;

    // geometria calculada en layout()
    private int px, py, pw, ph, gx, gy, gw, gh, cols, cardW;

    public AlbumScreen(List<String> vistos, List<String> contados) {
        super(Component.literal("Secretos de Sans"));
        this.vistos = new HashSet<>(vistos);
        this.contados = new HashSet<>(contados);
        this.catalog = AlbumCatalog.load();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void layout() {
        pw = Math.min(this.width - 16, 470);
        ph = Math.min(this.height - 16, 280);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;
        gx = px + SIDE_W + 8;
        gy = py + HEADER_H + 6;
        gw = pw - SIDE_W - 16;
        gh = ph - HEADER_H - DETAIL_H - 18;
        cols = Math.max(1, (gw + GAP) / (CARD_MIN_W + GAP));
        cardW = (gw - (cols - 1) * GAP) / cols;
    }

    private int foundCount() {
        int n = 0;
        for (AlbumCatalog.Entry e : catalog.entries()) {
            if (vistos.contains(e.id())) {
                n++;
            }
        }
        return n;
    }

    private int foundCount(String catId) {
        int n = 0;
        for (AlbumCatalog.Entry e : catalog.byCat(catId)) {
            if (vistos.contains(e.id())) {
                n++;
            }
        }
        return n;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick); // fondo del juego
        layout();

        List<AlbumCatalog.Category> cats = catalog.categories();
        if (cats.isEmpty()) {
            g.drawCenteredString(this.font, "No se ha podido cargar el catalogo de secretos",
                    this.width / 2, this.height / 2, 0xFFFF6B6B);
            return;
        }

        // panel
        g.fill(px, py, px + pw, py + ph, 0xF0101018);
        g.renderOutline(px, py, pw, ph, 0xFF3C3C5A);

        // cabecera + barra de progreso
        g.drawString(this.font, "Secretos de Sans", px + 10, py + 8, 0xFFFFD27F, true);
        int total = catalog.entries().size();
        int found = foundCount();
        String progreso = found + " / " + total;
        g.drawString(this.font, progreso, px + pw - 10 - this.font.width(progreso), py + 8, 0xFFFFFFFF, true);
        int barX = px + 10;
        int barY = py + 22;
        int barW = pw - 20;
        g.fill(barX, barY, barX + barW, barY + 5, 0xFF26263A);
        int fillW = total == 0 ? 0 : (int) ((long) barW * found / total);
        g.fill(barX, barY, barX + fillW, barY + 5, 0xFFFFC857);

        // categorias
        for (int i = 0; i < cats.size(); i++) {
            AlbumCatalog.Category c = cats.get(i);
            int y = py + HEADER_H + 6 + i * 24;
            int x0 = px + 6;
            int x1 = px + SIDE_W;
            boolean sel = i == catSel;
            boolean hover = mouseX >= x0 && mouseX < x1 && mouseY >= y && mouseY < y + 22;
            int bg = sel ? 0xFF2B2B44 : (hover ? 0xFF20202F : 0xFF16161F);
            g.fill(x0, y, x1, y + 22, bg);
            if (sel) {
                g.fill(x0, y, x0 + 2, y + 22, c.color());
            }
            g.renderItem(catalog.icon(c), x0 + 5, y + 3);
            String cnt = foundCount(c.id()) + "/" + catalog.byCat(c.id()).size();
            int cntW = this.font.width(cnt);
            String nombre = this.font.plainSubstrByWidth(c.name(), SIDE_W - 6 - 25 - cntW - 8);
            g.drawString(this.font, nombre, x0 + 25, y + 7, sel ? 0xFFFFFFFF : 0xFFB8B8C8, false);
            g.drawString(this.font, cnt, x1 - 4 - cntW, y + 7, 0xFF8A8AA0, false);
        }

        // tarjetas de la categoria elegida
        AlbumCatalog.Category cur = cats.get(catSel);
        List<AlbumCatalog.Entry> lista = catalog.byCat(cur.id());
        int rows = (lista.size() + cols - 1) / cols;
        int contentH = Math.max(0, rows * (CARD_H + GAP) - GAP);
        int maxScroll = Math.max(0, contentH - gh);
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        g.enableScissor(gx, gy, gx + gw, gy + gh);
        for (int i = 0; i < lista.size(); i++) {
            AlbumCatalog.Entry e = lista.get(i);
            int cx = gx + (i % cols) * (cardW + GAP);
            int cy = gy + (i / cols) * (CARD_H + GAP) - (int) scroll;
            if (cy + CARD_H < gy || cy > gy + gh) {
                continue;
            }
            boolean vis = vistos.contains(e.id());
            boolean told = contados.contains(e.id());
            boolean hover = mouseX >= cx && mouseX < cx + cardW && mouseX >= gx && mouseX < gx + gw
                    && mouseY >= Math.max(cy, gy) && mouseY < Math.min(cy + CARD_H, gy + gh);
            boolean sel = e.id().equals(entrySel);
            int bg = vis ? (hover ? 0xFF2A2A40 : 0xFF1E1E2E) : 0xFF14141C;
            g.fill(cx, cy, cx + cardW, cy + CARD_H, bg);
            if (sel) {
                g.renderOutline(cx, cy, cardW, CARD_H, 0xFFFFFFFF);
            } else if (vis) {
                g.renderOutline(cx, cy, cardW, CARD_H, 0xFF2F2F48);
            }
            if (vis) {
                g.fill(cx, cy, cx + 3, cy + CARD_H, cur.color());
                String nm = this.font.plainSubstrByWidth(e.name(), cardW - 14);
                g.drawString(this.font, nm, cx + 8, cy + 6, 0xFFFFFFFF, false);
                g.drawString(this.font, told ? "\u2714 Contado" : "Pendiente", cx + 8, cy + 18,
                        told ? 0xFF6FD18B : 0xFF9A9AAE, false);
            } else {
                g.drawString(this.font, "???", cx + 8, cy + 11, 0xFF55556B, false);
            }
        }
        g.disableScissor();

        // detalle
        int dx = gx;
        int dy = gy + gh + 6;
        g.fill(dx, dy, dx + gw, dy + DETAIL_H, 0xFF16161F);
        g.renderOutline(dx, dy, gw, DETAIL_H, 0xFF2F2F48);
        AlbumCatalog.Entry sel = entrySel == null ? null : catalog.entry(entrySel);
        if (sel == null) {
            g.drawString(this.font, "Elige un personaje para ver sus detalles.", dx + 8, dy + 8, 0xFF8A8AA0, false);
        } else if (!vistos.contains(sel.id())) {
            g.drawString(this.font, "???", dx + 8, dy + 6, 0xFF8A8AA0, true);
            g.drawString(this.font, "Aun no lo has encontrado. Explora el mundo.", dx + 8, dy + 20, 0xFF9A9AAE, false);
        } else {
            g.drawString(this.font, sel.name(), dx + 8, dy + 6, 0xFFFFD27F, true);
            if (contados.contains(sel.id())) {
                List<FormattedCharSequence> lineas = this.font.split(Component.literal(sel.dato()), gw - 16);
                int max = (DETAIL_H - 22) / 10;
                for (int i = 0; i < Math.min(lineas.size(), max); i++) {
                    g.drawString(this.font, lineas.get(i), dx + 8, dy + 20 + i * 10, 0xFFD6D6E4, false);
                }
            } else {
                g.drawString(this.font, "Habla con Sans para que te cuente algo curioso.", dx + 8, dy + 20,
                        0xFF9A9AAE, false);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        layout();
        List<AlbumCatalog.Category> cats = catalog.categories();
        for (int i = 0; i < cats.size(); i++) {
            int y = py + HEADER_H + 6 + i * 24;
            int x0 = px + 6;
            int x1 = px + SIDE_W;
            if (mouseX >= x0 && mouseX < x1 && mouseY >= y && mouseY < y + 22) {
                catSel = i;
                scroll = 0;
                entrySel = null;
                clic();
                return true;
            }
        }
        if (!cats.isEmpty() && mouseX >= gx && mouseX < gx + gw && mouseY >= gy && mouseY < gy + gh) {
            List<AlbumCatalog.Entry> lista = catalog.byCat(cats.get(catSel).id());
            for (int i = 0; i < lista.size(); i++) {
                int cx = gx + (i % cols) * (cardW + GAP);
                int cy = gy + (i / cols) * (CARD_H + GAP) - (int) scroll;
                if (mouseX >= cx && mouseX < cx + cardW && mouseY >= cy && mouseY < cy + CARD_H) {
                    entrySel = lista.get(i).id();
                    clic();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= scrollY * 18;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (SecretosKeys.ALBUM.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void clic() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
