package dev.sans.secretos.client;

import dev.sans.secretos.network.AlbumPayload;
import dev.sans.secretos.network.NuevoSecretoPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ClientHandlers {
    private ClientHandlers() {}

    public static void onAlbum(AlbumPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new AlbumScreen(payload.vistos(), payload.contados())));
    }

    public static void onNuevo(NuevoSecretoPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> SecretosHud.avisar(payload.id()));
    }
}
