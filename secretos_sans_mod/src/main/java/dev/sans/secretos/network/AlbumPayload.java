package dev.sans.secretos.network;

import dev.sans.secretos.SecretosSans;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> cliente: ids vistos y ids ya contados por Sans. */
public record AlbumPayload(List<String> vistos, List<String> contados) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AlbumPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SecretosSans.MOD_ID, "album"));

    private static final StreamCodec<ByteBuf, List<String>> LISTA =
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list());

    public static final StreamCodec<ByteBuf, AlbumPayload> STREAM_CODEC =
            StreamCodec.composite(LISTA, AlbumPayload::vistos, LISTA, AlbumPayload::contados, AlbumPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
