package dev.sans.secretos.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * Album de secretos: categorias a la izquierda (con barra de progreso y marcador animado),
 * tarjetas con avatar a la derecha (entrada escalonada, brillo al pasar el raton, desplazamiento suave)
 * y panel de detalle con el dato curioso que se escribe poco a poco.
 */
public class AlbumScreen extends Screen {
    private static final int SIDE_W = 132;
    private static final int HEADER_H = 42;
    private static final int DETAIL_H = 74;
    private static final int CARD_H = 38;
    private static final int GAP = 6;
    private static final int CARD_MIN_W = 108;

    private final Set<String> vistos;
    private final Set<String> contados;
    private final Set<String> nuevos;
    private final AlbumCatalog catalog;

    private final long abierto = Util.getMillis();
    private long cambioCat = Util.getMillis();
    private long cambioSel = 0;

    private int catSel = 0;
    private String entrySel = null;
    private double scroll = 0;
    private double scrollObjetivo = 0;
    private int maxScroll = 0;
    private float selY = -1f;
    private float progresoMostrado = 0f;
    private int rowH = 28;

    // geometria calculada en layout()
    private int px, py, pw, ph, gx, gy, gw, gh, cols, cardW;

    public AlbumScreen(List<String> vistos, List<String> contados) {
        super(Component.literal("Secretos de Sans"));
        this.vistos = new HashSet<>(vistos);
        this.contados = new HashSet<>(contados);
        this.nuevos = new HashSet<>(SecretosHud.NUEVOS);
        SecretosHud.NUEVOS.clear();
        this.catalog = AlbumCatalog.load();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ utilidades

    private static float ease(float t) {
        float x = Mth.clamp(t, 0f, 1f);
        return 1f - (1f - x) * (1f - x) * (1f - x);
    }

    private static int alfa(int argb, float f) {
        int a = (int) (((argb >>> 24) & 0xFF) * Mth.clamp(f, 0f, 1f));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    private static int oscurecer(int argb, float f) {
        int rr = (int) (((argb >> 16) & 0xFF) * f);
        int gg = (int) (((argb >> 8) & 0xFF) * f);
        int bb = (int) ((argb & 0xFF) * f);
        return (argb & 0xFF000000) | (rr << 16) | (gg << 8) | bb;
    }

    private void texto(GuiGraphics g, String s, int x, int y, int color, boolean sombra, float f) {
        int c = alfa(color, f);
        if (((c >>> 24) & 0xFF) < 12) {
            return; // el juego trata alfas muy bajos como opacos
        }
        g.drawString(this.font, s, x, y, c, sombra);
    }

    private void textoEscalado(GuiGraphics g, String s, float x, float y, float escala, int color, boolean sombra, float f) {
        int c = alfa(color, f);
        if (((c >>> 24) & 0xFF) < 12) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(escala, escala, 1f);
        g.drawString(this.font, s, 0, 0, c, sombra);
        g.pose().popPose();
    }

    private void layout() {
        float apertura = ease((Util.getMillis() - abierto) / 280f);
        pw = Math.min(this.width - 16, 480);
        ph = Math.min(this.height - 12, 300);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2 + (int) ((1f - apertura) * 18f);
        gx = px + SIDE_W + 8;
        gy = py + HEADER_H + 8;
        gw = pw - SIDE_W - 16;
        gh = ph - HEADER_H - DETAIL_H - 30;
        int nCats = Math.max(1, catalog.categories().size());
        rowH = Math.max(28, Math.min(48, (ph - HEADER_H - 26) / nCats));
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

    private boolean hayNuevos(String catId) {
        for (AlbumCatalog.Entry e : catalog.byCat(catId)) {
            if (nuevos.contains(e.id())) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick); // fondo del juego
        layout();
        long ahora = Util.getMillis();
        float apertura = ease((ahora - abierto) / 280f);

        List<AlbumCatalog.Category> cats = catalog.categories();
        if (cats.isEmpty()) {
            g.drawCenteredString(this.font, "No se ha podido cargar el catalogo de secretos",
                    this.width / 2, this.height / 2, 0xFFFF6B6B);
            return;
        }

        // panel
        g.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, alfa(0xFF000000, apertura));
        g.fill(px, py, px + pw, py + ph, alfa(0xF0111322, apertura));
        g.fillGradient(px, py, px + pw, py + HEADER_H, alfa(0xFF23274A, apertura), alfa(0xFF151833, apertura));
        g.fill(px, py + HEADER_H, px + pw, py + HEADER_H + 1, alfa(0xFF3B4170, apertura));
        g.renderOutline(px, py, pw, ph, alfa(0xFF3B4170, apertura));

        // cabecera
        textoEscalado(g, "Secretos de Sans", px + 12, py + 8, 1.3f, 0xFFFFD27F, true, apertura);
        int total = catalog.entries().size();
        int found = foundCount();
        float real = total == 0 ? 0f : (float) found / total;
        progresoMostrado += (real - progresoMostrado) * 0.08f;
        String progreso = found + " / " + total + "  \u00b7  " + Math.round(real * 100) + "%";
        texto(g, progreso, px + pw - 12 - this.font.width(progreso), py + 9, 0xFFFFFFFF, true, apertura);
        int barX = px + 12;
        int barY = py + 28;
        int barW = pw - 24;
        g.fill(barX, barY, barX + barW, barY + 6, alfa(0xFF1B1D33, apertura));
        int fillW = (int) (barW * progresoMostrado);
        if (fillW > 0) {
            g.fillGradient(barX, barY, barX + fillW, barY + 6, alfa(0xFFFFD166, apertura), alfa(0xFFFF9F43, apertura));
            // brillo que recorre la barra
            int brillo = (int) ((ahora / 12) % Math.max(1, fillW + 40)) - 20;
            int b0 = Math.max(barX, barX + brillo);
            int b1 = Math.min(barX + fillW, barX + brillo + 14);
            if (b1 > b0) {
                g.fill(b0, barY, b1, barY + 6, alfa(0x55FFFFFF, apertura));
            }
        }
        g.renderOutline(barX - 1, barY - 1, barW + 2, 8, alfa(0xFF33375C, apertura));

        // categorias
        float objetivoY = py + HEADER_H + 10 + catSel * rowH;
        if (selY < 0) {
            selY = objetivoY;
        }
        selY += (objetivoY - selY) * 0.3f;
        AlbumCatalog.Category curCat = cats.get(catSel);
        g.fill(px + 6, (int) selY, px + SIDE_W, (int) selY + rowH - 4, alfa(0xFF2B2F55, apertura));
        g.fill(px + 6, (int) selY, px + 9, (int) selY + rowH - 4, alfa(curCat.color(), apertura));
        for (int i = 0; i < cats.size(); i++) {
            AlbumCatalog.Category c = cats.get(i);
            int y = py + HEADER_H + 10 + i * rowH;
            int x0 = px + 6;
            int x1 = px + SIDE_W;
            int o = (rowH - 24) / 2;
            boolean sel = i == catSel;
            boolean hover = mouseX >= x0 && mouseX < x1 && mouseY >= y && mouseY < y + rowH - 4;
            if (hover && !sel) {
                g.fill(x0, y, x1, y + rowH - 4, alfa(0xFF1D2040, apertura));
            }
            int total2 = catalog.byCat(c.id()).size();
            int hall = foundCount(c.id());
            boolean completa = total2 > 0 && hall == total2;
            int salto = (sel || hover) ? -1 : 0;
            if (apertura > 0.6f) {
                g.renderItem(catalog.icon(c), x0 + 8, y + o + 3 + salto);
            }
            String cnt = (completa ? "\u2605 " : "") + hall + "/" + total2;
            int cntW = this.font.width(cnt);
            String nombre = this.font.plainSubstrByWidth(c.name(), SIDE_W - 8 - 28 - cntW - 6);
            texto(g, nombre, x0 + 28, y + o + 4, sel ? 0xFFFFFFFF : 0xFFB8BCD8, false, apertura);
            texto(g, cnt, x1 - 5 - cntW, y + o + 4, completa ? 0xFFFFD166 : 0xFF8A8FB5, false, apertura);
            // mini barra de progreso de la categoria
            int mbW = SIDE_W - 6 - 30;
            g.fill(x0 + 28, y + o + 17, x0 + 28 + mbW, y + o + 19, alfa(0xFF1B1D33, apertura));
            if (total2 > 0 && hall > 0) {
                g.fill(x0 + 28, y + o + 17, x0 + 28 + (mbW * hall / total2), y + o + 19, alfa(c.color(), apertura));
            }
            // punto de "nuevo"
            if (hayNuevos(c.id())) {
                float pulso = 0.6f + 0.4f * (float) Math.sin(ahora / 180.0);
                g.fill(x1 - 8, y + 2, x1 - 4, y + 6, alfa(0xFFFFD166, pulso * apertura));
            }
        }

        // tarjetas
        List<AlbumCatalog.Entry> lista = catalog.byCat(curCat.id());
        int rows = (lista.size() + cols - 1) / cols;
        int contentH = Math.max(0, rows * (CARD_H + GAP) - GAP);
        maxScroll = Math.max(0, contentH - gh);
        scrollObjetivo = Math.max(0, Math.min(scrollObjetivo, maxScroll));
        scroll += (scrollObjetivo - scroll) * 0.3;
        if (Math.abs(scrollObjetivo - scroll) < 0.3) {
            scroll = scrollObjetivo;
        }

        g.enableScissor(gx, gy, gx + gw, gy + gh);
        for (int i = 0; i < lista.size(); i++) {
            AlbumCatalog.Entry e = lista.get(i);
            float p = ease((ahora - cambioCat - i * 26L) / 240f) * apertura;
            if (p <= 0f) {
                continue;
            }
            int cx = gx + (i % cols) * (cardW + GAP);
            int base = gy + (i / cols) * (CARD_H + GAP) - (int) scroll;
            if (base + CARD_H < gy || base > gy + gh) {
                continue;
            }
            boolean vis = vistos.contains(e.id());
            boolean told = contados.contains(e.id());
            boolean hover = mouseX >= cx && mouseX < cx + cardW && mouseX >= gx && mouseX < gx + gw
                    && mouseY >= Math.max(base, gy) && mouseY < Math.min(base + CARD_H, gy + gh);
            boolean sel = e.id().equals(entrySel);
            int cy = base + (int) ((1f - p) * 10f) - (hover ? 1 : 0);

            int bg = vis ? (hover ? 0xFF2A2E52 : 0xFF1C1F3A) : 0xFF14162B;
            g.fill(cx, cy, cx + cardW, cy + CARD_H, alfa(bg, p));
            if (vis) {
                g.fillGradient(cx, cy, cx + cardW, cy + 2, alfa(curCat.color(), p), alfa(oscurecer(curCat.color(), 0.4f), p));
            }
            if (sel) {
                g.renderOutline(cx, cy, cardW, CARD_H, alfa(0xFFFFFFFF, p));
            } else if (hover && vis) {
                g.renderOutline(cx, cy, cardW, CARD_H, alfa(oscurecer(curCat.color(), 0.9f), p));
            } else {
                g.renderOutline(cx, cy, cardW, CARD_H, alfa(vis ? 0xFF2F3460 : 0xFF1F2140, p));
            }

            // avatar con inicial
            int av = 26;
            int ax = cx + 6;
            int ay = cy + (CARD_H - av) / 2 + 1;
            if (vis) {
                g.fillGradient(ax, ay, ax + av, ay + av, alfa(curCat.color(), p), alfa(oscurecer(curCat.color(), 0.5f), p));
                String ini = e.name().substring(0, 1).toUpperCase();
                float esc = 1.7f;
                float tx = ax + (av - this.font.width(ini) * esc) / 2f;
                float ty = ay + (av - 9 * esc) / 2f + 1f;
                textoEscalado(g, ini, tx, ty, esc, 0xFFFFFFFF, true, p);
                String nm = this.font.plainSubstrByWidth(e.name(), cardW - av - 20);
                texto(g, nm, ax + av + 7, cy + 8, 0xFFFFFFFF, false, p);
                texto(g, told ? "\u2714 Contado" : "Por contar", ax + av + 7, cy + 21,
                        told ? 0xFF6FD18B : 0xFF9A9FC4, false, p);
            } else {
                g.fill(ax, ay, ax + av, ay + av, alfa(0xFF1B1D36, p));
                textoEscalado(g, "?", ax + (av - this.font.width("?") * 1.7f) / 2f, ay + (av - 9 * 1.7f) / 2f + 1f,
                        1.7f, 0xFF3C4070, false, p);
                texto(g, "???", ax + av + 7, cy + 8, 0xFF4A4E7C, false, p);
                texto(g, "Sin descubrir", ax + av + 7, cy + 21, 0xFF383B64, false, p);
            }

            // marca de nuevo
            if (nuevos.contains(e.id())) {
                float pulso = 0.7f + 0.3f * (float) Math.sin(ahora / 200.0);
                int bx = cx + cardW - 33;
                g.fill(bx, cy + 4, bx + 29, cy + 14, alfa(0xFFFFC857, pulso * p));
                textoEscalado(g, "NUEVO", bx + 3, cy + 6, 0.75f, 0xFF1A1300, false, p);
            }
        }
        g.disableScissor();

        // indicador de desplazamiento
        if (maxScroll > 0) {
            int trackH = gh;
            int thumbH = Math.max(14, trackH * gh / (gh + maxScroll));
            int thumbY = gy + (int) ((trackH - thumbH) * (scroll / maxScroll));
            g.fill(gx + gw + 2, gy, gx + gw + 4, gy + trackH, alfa(0xFF1B1D33, apertura));
            g.fill(gx + gw + 2, thumbY, gx + gw + 4, thumbY + thumbH, alfa(curCat.color(), apertura));
        }

        // detalle
        int dx = gx;
        int dy = gy + gh + 6;
        g.fill(dx, dy, dx + gw, dy + DETAIL_H, alfa(0xFF161830, apertura));
        g.fillGradient(dx, dy, dx + 3, dy + DETAIL_H, alfa(curCat.color(), apertura), alfa(oscurecer(curCat.color(), 0.3f), apertura));
        g.renderOutline(dx, dy, gw, DETAIL_H, alfa(0xFF2F3460, apertura));
        AlbumCatalog.Entry sel = entrySel == null ? null : catalog.entry(entrySel);
        if (sel == null) {
            texto(g, "Elige un personaje para ver sus detalles.", dx + 12, dy + 10, 0xFF7C81AA, false, apertura);
            texto(g, "Los que Sans ya te ha contado guardan aqu\u00ed su dato curioso.", dx + 12, dy + 24, 0xFF5E6390, false, apertura);
        } else if (!vistos.contains(sel.id())) {
            textoEscalado(g, "???", dx + 12, dy + 8, 1.2f, 0xFF7C81AA, true, apertura);
            texto(g, "Todav\u00eda no lo has encontrado. Sigue explorando el mundo.", dx + 12, dy + 26, 0xFF9A9FC4, false, apertura);
        } else {
            textoEscalado(g, sel.name(), dx + 12, dy + 7, 1.2f, 0xFFFFD27F, true, apertura);
            if (contados.contains(sel.id())) {
                List<FormattedText> lineas = this.font.getSplitter()
                        .splitLines(Component.literal(sel.dato()), gw - 28, Style.EMPTY);
                int restantes = (int) ((ahora - cambioSel) / 14L);
                boolean escribiendo = false;
                int maxLineas = (DETAIL_H - 28) / 10;
                for (int i = 0; i < Math.min(lineas.size(), maxLineas); i++) {
                    String s = lineas.get(i).getString();
                    int n = Math.min(s.length(), Math.max(0, restantes));
                    texto(g, s.substring(0, n), dx + 12, dy + 24 + i * 10, 0xFFD9DCF2, false, apertura);
                    if (n < s.length()) {
                        escribiendo = true;
                        if ((ahora / 300) % 2 == 0) {
                            texto(g, "\u258c", dx + 12 + this.font.width(s.substring(0, n)), dy + 24 + i * 10,
                                    0xFFFFD27F, false, apertura);
                        }
                        break;
                    }
                    restantes -= s.length();
                }
                if (!escribiendo && lineas.size() > maxLineas) {
                    texto(g, "...", dx + gw - 24, dy + DETAIL_H - 12, 0xFF7C81AA, false, apertura);
                }
            } else {
                texto(g, "Habla con Sans para que te cuente algo curioso sobre \u00e9l.", dx + 12, dy + 26,
                        0xFF9A9FC4, false, apertura);
            }
        }

        // pie
        String tecla = SecretosKeys.ALBUM.getTranslatedKeyMessage().getString();
        String ayuda = "Rueda: desplazar  \u00b7  " + tecla + " / Esc: cerrar";
        texto(g, ayuda, px + pw - 10 - this.font.width(ayuda), py + ph - 12, 0xFF5E6390, false, apertura);
    }

    // ------------------------------------------------------------------ interaccion

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        layout();
        List<AlbumCatalog.Category> cats = catalog.categories();
        for (int i = 0; i < cats.size(); i++) {
            int y = py + HEADER_H + 10 + i * rowH;
            int x0 = px + 6;
            int x1 = px + SIDE_W;
            if (mouseX >= x0 && mouseX < x1 && mouseY >= y && mouseY < y + rowH - 4) {
                if (catSel != i) {
                    catSel = i;
                    scroll = 0;
                    scrollObjetivo = 0;
                    entrySel = null;
                    cambioCat = Util.getMillis();
                }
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
                    cambioSel = Util.getMillis();
                    nuevos.remove(entrySel);
                    clic();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scrollObjetivo = Math.max(0, Math.min(maxScroll, scrollObjetivo - scrollY * 24));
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
