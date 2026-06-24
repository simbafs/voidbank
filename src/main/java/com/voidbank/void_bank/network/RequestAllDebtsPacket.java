package com.voidbank.void_bank.network;

import com.voidbank.void_bank.VoidBank;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client → Server: request all online players' debt data for the debug tab.
 * Server validates OP permission before responding.
 */
public record RequestAllDebtsPacket() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RequestAllDebtsPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VoidBank.MODID, "request_all_debts"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestAllDebtsPacket> STREAM_CODEC =
            StreamCodec.unit(new RequestAllDebtsPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
