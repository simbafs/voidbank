package com.voidbank.void_bank.network;

import com.voidbank.void_bank.VoidBank;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record RequestPlayerDebtSyncPacket() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RequestPlayerDebtSyncPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VoidBank.MODID, "request_debt_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestPlayerDebtSyncPacket> STREAM_CODEC =
            StreamCodec.unit(new RequestPlayerDebtSyncPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RequestPlayerDebtSyncPacket packet, ServerPlayer player) {
        SyncPlayerDebtPacket.syncToPlayer(player);
    }
}
