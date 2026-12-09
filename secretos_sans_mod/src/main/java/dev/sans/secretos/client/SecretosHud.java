package dev.sans.secretos.client;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Aviso discreto arriba al centro cuando encuentras un personaje, y marca de "nuevo" para el album. */
public final class SecretosHud {
    private static final long DURACION = 3200L;
    private static long inicio = -1;

    /** Personajes encontrados desde la ultima vez que abriste el album. */
    public static final Set<String> NUEVOS = new LinkedHashSet<>();

    private SecretosHud() {}

    public static void avisar(String id) {
        NUEVOS.add(id);
        inicio = Util.getMillis();
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        if (inicio < 0) {
            return;
        }
        long t = Util.getMillis() - inicio;
        if (t > DURACION) {
            inicio = -1;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) {
            return;
        }
        float entra = Mth.clamp(t / 280f, 0f, 1f);
        float sale = Mth.clamp((DURACION - t) / 600f, 0f, 1f);
        float a = Math.min(entra, sale);

        String tecla = SecretosKeys.ALBUM.getTranslatedKeyMessage().getString();
        String texto = "\u2605 Nuevo secreto en el \u00e1lbum  [" + tecla + "]";
        int w = mc.font.width(texto) + 18;
        int x = (mc.getWindow().getGuiScaledWidth() - w) / 2;
        int y = 10 - (int) ((1 - entra) * 8);

        int alfaFondo = Math.max(10, (int) (0xC0 * a));
        int alfaTexto = Math.max(10, (int) (255 * a));
        g.fill(x, y, x + w, y + 16, (alfaFondo << 24) | 0x101018);
        g.fill(x, y + 15, x + w, y + 16, (alfaTexto << 24) | 0xFFC857);
        g.drawString(mc.font, texto, x + 9, y + 4, (alfaTexto << 24) | 0xFFE6A8, false);
    }
}
