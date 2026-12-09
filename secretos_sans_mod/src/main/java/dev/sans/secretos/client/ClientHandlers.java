package dev.sans.secretos.client;

import dev.sans.secretos.network.AlbumPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ClientHandlers {
    private ClientHandlers() {}

    public static void onAlbum(AlbumPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new AlbumScreen(payload.vistos(), payload.contados())));
    }
}
