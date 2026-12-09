package dev.sans.secretos.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public final class AlbumServicio {
    private AlbumServicio() {}

    /** Lee los tags del jugador (visto_<id>, contado_<id>) y se los manda a su cliente. */
    public static void enviar(ServerPlayer jugador) {
        List<String> vistos = new ArrayList<>();
        List<String> contados = new ArrayList<>();
        for (String tag : jugador.getTags()) {
            if (tag.startsWith("visto_")) {
                vistos.add(tag.substring("visto_".length()));
            } else if (tag.startsWith("contado_")) {
                contados.add(tag.substring("contado_".length()));
            }
        }
        PacketDistributor.sendToPlayer(jugador, new AlbumPayload(vistos, contados));
    }
}
