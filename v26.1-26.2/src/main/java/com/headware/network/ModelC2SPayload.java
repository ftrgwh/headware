package com.headware.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ModelC2SPayload(byte[] data) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ModelC2SPayload> ID = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(Protocol.NAMESPACE, Protocol.MODEL_PATH));
    public static final StreamCodec<FriendlyByteBuf, ModelC2SPayload> CODEC =
            CustomPacketPayload.codec(ModelC2SPayload::write, ModelC2SPayload::read);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeByteArray(data);
    }

    private static ModelC2SPayload read(FriendlyByteBuf buffer) {
        return new ModelC2SPayload(buffer.readByteArray(Protocol.MAX_PAYLOAD_BYTES));
    }
}
