package com.voidbank.void_bank.network;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.client.screen.VoidBankScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server → Client: result of a repay attempt with detail message.
 */
public record RepayResultPacket(boolean success, String message) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RepayResultPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VoidBank.MODID, "repay_result"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RepayResultPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, RepayResultPacket::success,
                    ByteBufCodecs.STRING_UTF8, RepayResultPacket::message,
                    RepayResultPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(RepayResultPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof VoidBankScreen screen) {
                screen.receiveRepayResult(packet);
            }
        });
    }
}
