package com.headware.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class HeadwareNetwork {
    private HeadwareNetwork() {
    }

    public static void registerPayloads() {
        PayloadTypeRegistry.serverboundPlay().registerLarge(
                ModelC2SPayload.ID, ModelC2SPayload.CODEC, Protocol.MAX_PAYLOAD_BYTES);
        PayloadTypeRegistry.clientboundPlay().registerLarge(
                ModelS2CPayload.ID, ModelS2CPayload.CODEC, Protocol.MAX_PAYLOAD_BYTES);
    }

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(ModelC2SPayload.ID, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(
                    () -> ServerModelSync.accept(context.server(), player, payload.data()));
        });
        ServerPlayConnectionEvents.JOIN.register(
                (handler, sender, server) -> ServerModelSync.onJoin(server, handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) -> ServerModelSync.onDisconnect(handler.player));
    }
}
