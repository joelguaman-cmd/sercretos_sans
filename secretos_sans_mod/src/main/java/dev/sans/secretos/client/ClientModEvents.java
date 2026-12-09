package dev.sans.secretos.client;

import dev.sans.secretos.SecretosSans;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid = SecretosSans.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void registrarTeclas(RegisterKeyMappingsEvent event) {
        event.register(SecretosKeys.ALBUM);
    }
}
