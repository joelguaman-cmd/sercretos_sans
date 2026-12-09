package dev.sans.secretos.client;

import dev.sans.secretos.SecretosSans;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** La voz de Sans mientras se escribe su dato en el album (sounds.json: voz_sans, 3 frases al azar). */
public final class SecretosVoz {
    private static final SoundEvent VOZ = SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(SecretosSans.MOD_ID, "voz_sans"));
    private static SoundInstance actual;

    private SecretosVoz() {}

    /** Empieza una frase de voz si no hay ninguna sonando. */
    public static void hablar() {
        SoundManager sm = Minecraft.getInstance().getSoundManager();
        if (actual != null && sm.isActive(actual)) {
            return;
        }
        actual = SimpleSoundInstance.forUI(VOZ, 1.0F, 0.6F);
        sm.play(actual);
    }

    public static void parar() {
        if (actual != null) {
            Minecraft.getInstance().getSoundManager().stop(actual);
            actual = null;
        }
    }
}
