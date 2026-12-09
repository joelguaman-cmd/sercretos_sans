package dev.sans.secretos.network;

import dev.sans.secretos.SecretosSans;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Cliente -> servidor: "mandame mi album" (al pulsar la tecla). */
public record PedirAlbumPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PedirAlbumPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SecretosSans.MOD_ID, "pedir_album"));

    public static final PedirAlbumPayload INSTANCE = new PedirAlbumPayload();

    public static final StreamCodec<ByteBuf, PedirAlbumPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
