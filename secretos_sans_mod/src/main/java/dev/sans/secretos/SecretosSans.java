package dev.sans.secretos;

import dev.sans.secretos.client.ClientHandlers;
import dev.sans.secretos.network.AlbumPayload;
import dev.sans.secretos.network.AlbumServicio;
import dev.sans.secretos.network.NuevoSecretoPayload;
import dev.sans.secretos.network.PedirAlbumPayload;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Album de secretos de Sans.
 * El servidor lee los tags visto_<id> y contado_<id> del jugador y se los manda al cliente,
 * que abre una pantalla con las categorias y los personajes encontrados.
 */
@Mod(SecretosSans.MOD_ID)
public class SecretosSans {
    public static final String MOD_ID = "secretos_sans";

    public SecretosSans(IEventBus modEventBus) {
        modEventBus.addListener(SecretosSans::registrarPayloads);
        NeoForge.EVENT_BUS.addListener(SecretosSans::registrarComandos);
    }

    private static void registrarPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        // Se usan lambdas para no cargar clases de cliente en un servidor dedicado
        registrar.playToClient(AlbumPayload.TYPE, AlbumPayload.STREAM_CODEC,
                (payload, ctx) -> ClientHandlers.onAlbum(payload, ctx));
        registrar.playToClient(NuevoSecretoPayload.TYPE, NuevoSecretoPayload.STREAM_CODEC,
                (payload, ctx) -> ClientHandlers.onNuevo(payload, ctx));
        registrar.playToServer(PedirAlbumPayload.TYPE, PedirAlbumPayload.STREAM_CODEC,
                (payload, ctx) -> {
                    if (ctx.player() instanceof ServerPlayer jugador) {
                        AlbumServicio.enviar(jugador);
                    }
                });
    }

    private static void registrarComandos(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("secretos").executes(ctx -> {
            AlbumServicio.enviar(ctx.getSource().getPlayerOrException());
            return 1;
        }));
    }
}
