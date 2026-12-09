package dev.sans.secretos.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public final class SecretosKeys {
    private SecretosKeys() {}

    public static final KeyMapping ALBUM = new KeyMapping(
            "key.secretos_sans.album", InputConstants.KEY_K, "key.categories.secretos_sans");
}
