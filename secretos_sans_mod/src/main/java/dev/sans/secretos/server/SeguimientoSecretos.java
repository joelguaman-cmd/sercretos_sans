package dev.sans.secretos.server;

import dev.sans.secretos.SecretosSans;
import dev.sans.secretos.network.NuevoSecretoPayload;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Cada medio segundo compara los tags visto_<id> de cada jugador con los que tenia antes.
 * Si hay uno nuevo: un tintineo suave y un aviso discreto en pantalla (sin importar quien puso el tag).
 */
@EventBusSubscriber(modid = SecretosSans.MOD_ID)
public final class SeguimientoSecretos {
    private static final Map<UUID, Set<String>> CONOCIDOS = new HashMap<>();

    private SeguimientoSecretos() {}

    private static Set<String> vistos(ServerPlayer jugador) {
        Set<String> res = new HashSet<>();
        for (String tag : jugador.getTags()) {
            if (tag.startsWith("visto_")) {
                res.add(tag.substring("visto_".length()));
            }
        }
        return res;
    }

    @SubscribeEvent
    public static void alEntrar(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer jugador) {
            CONOCIDOS.put(jugador.getUUID(), vistos(jugador));
        }
    }

    @SubscribeEvent
    public static void alSalir(PlayerEvent.PlayerLoggedOutEvent event) {
        CONOCIDOS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void alTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer jugador) || jugador.tickCount % 10 != 0) {
            return;
        }
        Set<String> actuales = vistos(jugador);
        Set<String> antes = CONOCIDOS.get(jugador.getUUID());
        if (antes != null) {
            for (String id : actuales) {
                if (!antes.contains(id)) {
                    jugador.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.35F, 1.6F);
                    PacketDistributor.sendToPlayer(jugador, new NuevoSecretoPayload(id));
                }
            }
        }
        CONOCIDOS.put(jugador.getUUID(), actuales);
    }
}
