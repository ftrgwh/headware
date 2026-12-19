package com.headware.network;

import com.headware.client.EarModel;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class ServerModelSync {
    private static final Logger LOGGER = LoggerFactory.getLogger("headware");
    private static final Map<UUID, byte[]> MODELS = new HashMap<>();
    private static final Map<UUID, Long> UPDATED_AT = new HashMap<>();
    private static final long MIN_INTERVAL_MS = 250L;

    private ServerModelSync() {
    }

    static void accept(MinecraftServer server, ServerPlayer player, byte[] compressed) {
        if (player.hasDisconnected()) {
            return;
        }
        UUID owner = player.getUUID();
        if (compressed.length == 0 || compressed.length > Protocol.MAX_PAYLOAD_BYTES) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - UPDATED_AT.getOrDefault(owner, 0L) < MIN_INTERVAL_MS) {
            return;
        }
        if (!isValidModel(owner, compressed)) {
            return;
        }
        UPDATED_AT.put(owner, now);
        byte[] previous = MODELS.put(owner, compressed);
        if (previous != null && Arrays.equals(previous, compressed)) {
            return;
        }
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other.getUUID().equals(owner)) {
                continue;
            }
            sendTo(other, owner, compressed);
        }
    }

    static void onJoin(MinecraftServer server, ServerPlayer player) {
        for (Map.Entry<UUID, byte[]> entry : MODELS.entrySet()) {
            UUID owner = entry.getKey();
            if (owner.equals(player.getUUID())) {
                continue;
            }
            if (server.getPlayerList().getPlayer(owner) == null) {
                continue;
            }
            sendTo(player, owner, entry.getValue());
        }
    }

    static void onDisconnect(ServerPlayer player) {
        UUID owner = player.getUUID();
        MODELS.remove(owner);
        UPDATED_AT.remove(owner);
    }

    private static void sendTo(ServerPlayer receiver, UUID owner, byte[] compressed) {
        if (!ServerPlayNetworking.canSend(receiver, ModelS2CPayload.ID)) {
            return;
        }
        ServerPlayNetworking.send(receiver, new ModelS2CPayload(owner, compressed));
    }

    private static boolean isValidModel(UUID owner, byte[] compressed) {
        try {
            String json = new String(
                    ModelCodec.decompress(compressed, Protocol.MAX_MODEL_BYTES),
                    StandardCharsets.UTF_8);
            EarModel.parse(json);
            return true;
        } catch (RuntimeException failure) {
            LOGGER.warn("Rejected an invalid model from {}", owner, failure);
            return false;
        }
    }
}
