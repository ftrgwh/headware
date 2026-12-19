package com.headware.network;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ModelS2CPayload(UUID owner, byte[] data) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ModelS2CPayload> ID = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(Protocol.NAMESPACE, Protocol.MODEL_STATE_PATH));
    public static final StreamCodec<FriendlyByteBuf, ModelS2CPayload> CODEC =
            CustomPacketPayload.codec(ModelS2CPayload::write, ModelS2CPayload::read);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeUUID(owner);
        buffer.writeByteArray(data);
    }

    private static ModelS2CPayload read(FriendlyByteBuf buffer) {
        UUID owner = buffer.readUUID();
        return new ModelS2CPayload(owner, buffer.readByteArray(Protocol.MAX_PAYLOAD_BYTES));
    }
}
