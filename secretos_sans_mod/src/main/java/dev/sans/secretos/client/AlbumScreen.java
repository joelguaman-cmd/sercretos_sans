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
 * Album de secretos. Categorias a la izquierda, tarjetas a la derecha y detalle abajo.
 * Animaciones: panel que entra, particulas, titulo que brilla, tarjetas que "saltan" al aparecer,
 * brillo al pasar el raton, onda al elegir, desplazamiento suave y dato que se escribe con la voz de Sans.
 */
public class AlbumScreen extends Screen {
    private static final int SIDE_W = 136;
    private static final int HEADER_H = 44;
    private static final int DETAIL_H = 104;
    private static final int CARD_H = 40;
    private static final int GAP = 6;
    private static final int CARD_MIN_W = 112;
    private static final long MS_POR_LETRA = 15L;

    private final Set<String> vistos;
    private final Set<String> contados;
    private final Set<String> nuevos;
    private final AlbumCatalog catalog;

    private final long abierto = Util.getMillis();
    private long cambioCat = Util.getMillis();
    private long cambioSel = 0;
    private long ondaInicio = -1;
    private String ondaId = null;

    private int catSel = 0;
    private String entrySel = null;
    private double scroll = 0;
    private double scrollObjetivo = 0;
    private int maxScroll = 0;
    private int detalleScroll = 0;
    private float selY = -1f;
    private float progresoMostrado = 0f;
    private int rowH = 28;

    // geometria calculada en layout()
    private int px, py, pw, ph, gx, gy, gw, gh, cols, cardW, dx, dy;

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

    @Override
    public void removed() {
        SecretosVoz.parar();
        super.removed();
    }

    // ------------------------------------------------------------------ utilidades

    private static float ease(float t) {
        float x = Mth.clamp(t, 0f, 1f);
        return 1f - (1f - x) * (1f - x) * (1f - x);
    }

    private static float easeOutBack(float t) {
        float x = Mth.clamp(t, 0f, 1f) - 1f;
        float c1 = 1.70158f;
        return 1f + (c1 + 1f) * x * x * x + c1 * x * x;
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

    private static int mezclar(int a, int b, float t) {
        float k = Mth.clamp(t, 0f, 1f);
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ar + (br - ar) * k);
        int gg = (int) (ag + (bg - ag) * k);
        int bl = (int) (ab + (bb - ab) * k);
        return 0xFF000000 | (r << 16) | (gg << 8) | bl;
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
        float apertura = ease((Util.getMillis() - abierto) / 300f);
        pw = Math.min(this.width - 16, 520);
        ph = Math.min(this.height - 12, 330);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2 + (int) ((1f - apertura) * 20f);
        gx = px + SIDE_W + 8;
        gy = py + HEADER_H + 8;
        gw = pw - SIDE_W - 18;
        gh = ph - HEADER_H - DETAIL_H - 30;
        dx = gx;
        dy = gy + gh + 6;
        int nCats = Math.max(1, catalog.categories().size());
        rowH = Math.max(28, Math.min(56, (ph - HEADER_H - 26) / nCats));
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

    private List<FormattedText> lineasDe(AlbumCatalog.Entry e, int ancho) {
        return this.font.getSplitter().splitLines(Component.literal(e.dato()), ancho, Style.EMPTY);
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick); // fondo del juego
        layout();
        long ahora = Util.getMillis();
        float seg = ahora / 1000f;
        float apertura = ease((ahora - abierto) / 300f);

        List<AlbumCatalog.Category> cats = catalog.categories();
        if (cats.isEmpty()) {
            g.drawCenteredString(this.font, "No se ha podido cargar el catalogo de secretos",
                    this.width / 2, this.height / 2, 0xFFFF6B6B);
            return;
        }
        AlbumCatalog.Category curCat = cats.get(catSel);

        // panel con borde que respira
        float respira = 0.5f + 0.5f * (float) Math.sin(seg * 1.6f);
        g.fill(px - 2, py - 2, px + pw + 2, py + ph + 2, alfa(mezclar(0xFF1A1D38, curCat.color(), 0.25f + 0.2f * respira), apertura));
        g.fillGradient(px, py, px + pw, py + ph, alfa(0xF0151834, apertura), alfa(0xF00D0F20, apertura));

        // particulas flotando
        g.enableScissor(px, py, px + pw, py + ph);
        for (int i = 0; i < 30; i++) {
            float fx = (i * 0.6180339f) % 1f;
            int x = px + (int) (fx * pw + Math.sin(seg * 0.8f + i) * 8);
            float fy = 1f - ((seg * 0.045f + i * 0.137f) % 1f);
            int y = py + (int) (fy * ph);
            float a = (float) Math.sin(fy * Math.PI) * 0.35f * apertura;
            int s = (i % 3 == 0) ? 2 : 1;
            g.fill(x, y, x + s, y + s, alfa(curCat.color(), a));
        }
        g.disableScissor();

        // cabecera
        g.fillGradient(px, py, px + pw, py + HEADER_H, alfa(0xFF262B54, apertura), alfa(0xFF171A38, apertura));
        g.fill(px, py + HEADER_H, px + pw, py + HEADER_H + 1, alfa(0xFF3B4170, apertura));
        int colTitulo = mezclar(0xFFFFC857, 0xFFFFF3CF, 0.5f + 0.5f * (float) Math.sin(seg * 2.2f));
        textoEscalado(g, "Secretos de Sans", px + 12, py + 8, 1.4f, colTitulo, true, apertura);
        int total = catalog.entries().size();
        int found = foundCount();
        float real = total == 0 ? 0f : (float) found / total;
        progresoMostrado += (real - progresoMostrado) * 0.08f;
        String progreso = found + " / " + total + "  \u00b7  " + Math.round(real * 100) + "%";
        texto(g, progreso, px + pw - 12 - this.font.width(progreso), py + 9, 0xFFFFFFFF, true, apertura);
        int barX = px + 12;
        int barY = py + 30;
        int barW = pw - 24;
        g.fill(barX, barY, barX + barW, barY + 6, alfa(0xFF1B1D33, apertura));
        int fillW = (int) (barW * progresoMostrado);
        if (fillW > 0) {
            g.fillGradient(barX, barY, barX + fillW, barY + 6, alfa(0xFFFFD166, apertura), alfa(0xFFFF9F43, apertura));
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
        g.fillGradient(px + 6, (int) selY, px + SIDE_W, (int) selY + rowH - 4,
                alfa(0xFF343A6E, apertura), alfa(0xFF23274A, apertura));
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
                g.fill(x0, y, x1, y + rowH - 4, alfa(0xFF1F2344, apertura));
                g.fill(x0, y, x0 + 2, y + rowH - 4, alfa(c.color(), apertura * 0.7f));
            }
            int total2 = catalog.byCat(c.id()).size();
            int hall = foundCount(c.id());
            boolean completa = total2 > 0 && hall == total2;
            int salto = sel ? (int) Math.round(Math.sin(seg * 4f)) : (hover ? -1 : 0);
            if (apertura > 0.6f) {
                g.renderItem(catalog.icon(c), x0 + 8, y + o + 3 + salto);
            }
            String cnt = (completa ? "\u2605 " : "") + hall + "/" + total2;
            int cntW = this.font.width(cnt);
            String nombre = this.font.plainSubstrByWidth(c.name(), SIDE_W - 8 - 28 - cntW - 6);
            texto(g, nombre, x0 + 28, y + o + 4, sel ? 0xFFFFFFFF : 0xFFB8BCD8, false, apertura);
            int colCnt = completa ? mezclar(0xFFFFD166, 0xFFFFFFFF, 0.5f + 0.5f * (float) Math.sin(seg * 3f)) : 0xFF8A8FB5;
            texto(g, cnt, x1 - 5 - cntW, y + o + 4, colCnt, false, apertura);
            int mbW = SIDE_W - 6 - 30;
            g.fill(x0 + 28, y + o + 17, x0 + 28 + mbW, y + o + 19, alfa(0xFF1B1D33, apertura));
            if (total2 > 0 && hall > 0) {
                g.fill(x0 + 28, y + o + 17, x0 + 28 + (mbW * hall / total2), y + o + 19, alfa(c.color(), apertura));
            }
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
            float p = Mth.clamp((ahora - cambioCat - i * 24L) / 320f, 0f, 1f) * apertura;
            if (p <= 0f) {
                continue;
            }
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
            float escala = 0.75f + 0.25f * easeOutBack(p);
            float af = ease(p * 1.4f);

            g.pose().pushPose();
            g.pose().translate(cx + cardW / 2f, cy + CARD_H / 2f - (hover ? 1f : 0f), 0);
            g.pose().scale(escala, escala, 1f);
            g.pose().translate(-cardW / 2f, -CARD_H / 2f, 0);

            int bg = vis ? (hover ? 0xFF2C3156 : 0xFF1D213F) : 0xFF14172E;
            g.fill(0, 0, cardW, CARD_H, alfa(bg, af));
            if (vis) {
                g.fillGradient(0, 0, cardW, 2, alfa(curCat.color(), af), alfa(oscurecer(curCat.color(), 0.4f), af));
            }
            float latido = 0.65f + 0.35f * (float) Math.sin(seg * 5f);
            if (sel) {
                g.renderOutline(0, 0, cardW, CARD_H, alfa(0xFFFFFFFF, af));
            } else if (hover && vis) {
                g.renderOutline(0, 0, cardW, CARD_H, alfa(curCat.color(), af * latido));
            } else {
                g.renderOutline(0, 0, cardW, CARD_H, alfa(vis ? 0xFF303666 : 0xFF1F2243, af));
            }

            int av = 28;
            int ax = 6;
            int ay = (CARD_H - av) / 2 + 1;
            if (vis) {
                g.fillGradient(ax, ay, ax + av, ay + av, alfa(curCat.color(), af), alfa(oscurecer(curCat.color(), 0.5f), af));
                String ini = e.name().substring(0, 1).toUpperCase();
                float esc = 1.8f;
                float tx = ax + (av - this.font.width(ini) * esc) / 2f;
                float ty = ay + (av - 9 * esc) / 2f + 1f;
                textoEscalado(g, ini, tx, ty, esc, 0xFFFFFFFF, true, af);
                String nm = this.font.plainSubstrByWidth(e.name(), cardW - av - 22);
                texto(g, nm, ax + av + 7, 9, 0xFFFFFFFF, false, af);
                texto(g, told ? "\u2714 Contado" : "Por contar", ax + av + 7, 22,
                        told ? 0xFF6FD18B : 0xFF9A9FC4, false, af);
            } else {
                g.fill(ax, ay, ax + av, ay + av, alfa(0xFF1B1D36, af));
                textoEscalado(g, "?", ax + (av - this.font.width("?") * 1.8f) / 2f, ay + (av - 9 * 1.8f) / 2f + 1f,
                        1.8f, 0xFF3C4070, false, af);
                texto(g, "???", ax + av + 7, 9, 0xFF4A4E7C, false, af);
                texto(g, "Sin descubrir", ax + av + 7, 22, 0xFF383B64, false, af);
            }
            if (nuevos.contains(e.id())) {
                float pulso = 0.7f + 0.3f * (float) Math.sin(ahora / 200.0);
                int bx = cardW - 33;
                g.fill(bx, 4, bx + 29, 14, alfa(0xFFFFC857, pulso * af));
                textoEscalado(g, "NUEVO", bx + 3, 6, 0.75f, 0xFF1A1300, false, af);
            }
            g.pose().popPose();

            // onda al elegir
            if (e.id().equals(ondaId) && ondaInicio >= 0) {
                float t = (ahora - ondaInicio) / 420f;
                if (t >= 1f) {
                    ondaInicio = -1;
                } else {
                    int grow = (int) (ease(t) * 8);
                    g.renderOutline(cx - grow, cy - grow, cardW + grow * 2, CARD_H + grow * 2,
                            alfa(curCat.color(), 1f - t));
                }
            }
        }
        g.disableScissor();

        if (maxScroll > 0) {
            int thumbH = Math.max(14, gh * gh / (gh + maxScroll));
            int thumbY = gy + (int) ((gh - thumbH) * (scroll / maxScroll));
            g.fill(gx + gw + 3, gy, gx + gw + 5, gy + gh, alfa(0xFF1B1D33, apertura));
            g.fill(gx + gw + 3, thumbY, gx + gw + 5, thumbY + thumbH, alfa(curCat.color(), apertura));
        }

        // detalle
        g.fill(dx, dy, dx + gw, dy + DETAIL_H, alfa(0xFF161933, apertura));
        g.fillGradient(dx, dy, dx + 3, dy + DETAIL_H, alfa(curCat.color(), apertura), alfa(oscurecer(curCat.color(), 0.3f), apertura));
        g.renderOutline(dx, dy, gw, DETAIL_H, alfa(0xFF303666, apertura));
        AlbumCatalog.Entry sel = entrySel == null ? null : catalog.entry(entrySel);
        if (sel == null) {
            texto(g, "Elige un personaje para ver sus detalles.", dx + 14, dy + 12, 0xFF8388B0, false, apertura);
            texto(g, "Los que Sans ya te ha contado guardan aqu\u00ed su dato curioso.", dx + 14, dy + 26, 0xFF626799, false, apertura);
        } else if (!vistos.contains(sel.id())) {
            textoEscalado(g, "???", dx + 14, dy + 10, 1.4f, 0xFF7C81AA, true, apertura);
            texto(g, "Todav\u00eda no lo has encontrado. Sigue explorando el mundo.", dx + 14, dy + 32, 0xFF9A9FC4, false, apertura);
        } else {
            // avatar grande con destello
            int av = 40;
            int ax = dx + 12;
            int ay = dy + 10;
            g.fillGradient(ax, ay, ax + av, ay + av, alfa(curCat.color(), apertura), alfa(oscurecer(curCat.color(), 0.5f), apertura));
            String ini = sel.name().substring(0, 1).toUpperCase();
            textoEscalado(g, ini, ax + (av - this.font.width(ini) * 2.4f) / 2f, ay + (av - 9 * 2.4f) / 2f + 1f,
                    2.4f, 0xFFFFFFFF, true, apertura);
            g.enableScissor(ax, ay, ax + av, ay + av);
            int sx = ax - 12 + (int) ((ahora / 14) % (av + 40));
            g.fill(sx, ay, sx + 6, ay + av, alfa(0x40FFFFFF, apertura));
            g.disableScissor();
            g.renderOutline(ax, ay, av, av, alfa(0xFFFFFFFF, apertura * 0.35f));

            int tx = ax + av + 12;
            int anchoTexto = gw - (tx - dx) - 14;
            textoEscalado(g, sel.name(), tx, dy + 8, 1.3f, 0xFFFFD27F, true, apertura);
            if (contados.contains(sel.id())) {
                List<FormattedText> lineas = lineasDe(sel, anchoTexto);
                int totalLetras = 0;
                for (FormattedText l : lineas) {
                    totalLetras += l.getString().length();
                }
                int reveladas = (int) ((ahora - cambioSel) / MS_POR_LETRA);
                if (reveladas < totalLetras) {
                    SecretosVoz.hablar();
                }
                int maxLineas = (DETAIL_H - 34) / 10;
                detalleScroll = Math.max(0, Math.min(detalleScroll, Math.max(0, lineas.size() - maxLineas)));
                int resto = reveladas;
                boolean cursorPuesto = false;
                for (int i = 0; i < lineas.size(); i++) {
                    String s = lineas.get(i).getString();
                    int n = Math.max(0, Math.min(s.length(), resto));
                    resto -= s.length();
                    if (i >= detalleScroll && i < detalleScroll + maxLineas) {
                        int yy = dy + 28 + (i - detalleScroll) * 10;
                        texto(g, s.substring(0, n), tx, yy, 0xFFDADDF3, false, apertura);
                        if (n < s.length() && !cursorPuesto) {
                            cursorPuesto = true;
                            if ((ahora / 300) % 2 == 0) {
                                texto(g, "\u258c", tx + this.font.width(s.substring(0, n)), yy, 0xFFFFD27F, false, apertura);
                            }
                        }
                    }
                }
                if (lineas.size() > maxLineas) {
                    if (detalleScroll > 0) {
                        texto(g, "\u25b2", dx + gw - 14, dy + 28, 0xFF8388B0, false, apertura);
                    }
                    if (detalleScroll + maxLineas < lineas.size()) {
                        texto(g, "\u25bc", dx + gw - 14, dy + DETAIL_H - 14, 0xFF8388B0, false, apertura);
                    }
                }
            } else {
                texto(g, "Habla con Sans para que te cuente algo curioso sobre \u00e9l.", tx, dy + 30, 0xFF9A9FC4, false, apertura);
            }
        }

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
                    detalleScroll = 0;
                    cambioCat = Util.getMillis();
                    SecretosVoz.parar();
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
                    detalleScroll = 0;
                    ondaId = entrySel;
                    ondaInicio = cambioSel;
                    nuevos.remove(entrySel);
                    SecretosVoz.parar();
                    clic();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        layout();
        if (mouseX >= dx && mouseX < dx + gw && mouseY >= dy && mouseY < dy + DETAIL_H) {
            detalleScroll = Math.max(0, detalleScroll - (int) Math.signum(scrollY));
            return true;
        }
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
