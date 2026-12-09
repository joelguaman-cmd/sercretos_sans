package dev.sans.secretos.network;

import dev.sans.secretos.SecretosSans;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> cliente: "acabas de encontrar este personaje" (para el aviso sutil). */
public record NuevoSecretoPayload(String id) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<NuevoSecretoPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SecretosSans.MOD_ID, "nuevo_secreto"));

    public static final StreamCodec<io.netty.buffer.ByteBuf, NuevoSecretoPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, NuevoSecretoPayload::id, NuevoSecretoPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
