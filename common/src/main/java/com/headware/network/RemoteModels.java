package com.headware.network;

import com.headware.client.EarModel;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RemoteModels {
    private static final Logger LOGGER = LoggerFactory.getLogger("headware");
    private static final Map<UUID, EarModel> MODELS = new ConcurrentHashMap<>();

    private RemoteModels() {
    }

    public static void accept(UUID owner, byte[] compressed) {
        if (owner == null || compressed.length == 0) {
            return;
        }
        try {
            String json = new String(
                    ModelCodec.decompress(compressed, Protocol.MAX_MODEL_BYTES),
                    StandardCharsets.UTF_8);
            MODELS.put(owner, EarModel.parse(json));
        } catch (RuntimeException failure) {
            LOGGER.warn("Ignored an unreadable model from {}", owner, failure);
        }
    }

    public static EarModel get(UUID owner) {
        return owner == null ? null : MODELS.get(owner);
    }

    public static void clear() {
        MODELS.clear();
    }
}
