package com.headware.client;

import com.headware.network.ModelC2SPayload;
import com.headware.network.ModelCodec;
import com.headware.network.ModelS2CPayload;
import com.headware.network.RemoteModels;
import java.nio.charset.StandardCharsets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class ClientModelSync {
    private static final Logger LOGGER = LoggerFactory.getLogger("headware");

    private ClientModelSync() {
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ModelS2CPayload.ID,
                (payload, context) -> RemoteModels.accept(payload.owner(), payload.data()));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            RemoteModels.clear();
            publish();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RemoteModels.clear());
    }

    static void publishLater() {
        Minecraft.getInstance().execute(ClientModelSync::publish);
    }

    static void publish() {
        if (!HeadwareClient.config().share()) {
            return;
        }
        String json = EarState.text();
        if (json == null || json.isEmpty()) {
            return;
        }
        byte[] compressed;
        try {
            compressed = ModelCodec.compress(json.getBytes(StandardCharsets.UTF_8));
        } catch (RuntimeException failure) {
            LOGGER.warn("Could not share the model", failure);
            return;
        }
        try {
            if (!ClientPlayNetworking.canSend(ModelC2SPayload.ID)) {
                return;
            }
        } catch (RuntimeException notConnected) {
            return;
        }
        ClientPlayNetworking.send(new ModelC2SPayload(compressed));
    }
}
