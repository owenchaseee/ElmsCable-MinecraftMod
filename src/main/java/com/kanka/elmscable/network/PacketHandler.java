package com.kanka.elmscable.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

// NeoForge 1.21.1 otomasyonu sayesinde "bus = ..." kısmına gerek kalmadı!
@EventBusSubscriber(modid = "elms_cable")
public class PacketHandler {

    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1.0");

        // Paketi sunucuya gönderilecek şekilde kaydediyoruz
        registrar.playToServer(
                CableConnectionPayload.TYPE,
                CableConnectionPayload.STREAM_CODEC,
                (payload, context) -> payload.handle(context)
        );
    }
}