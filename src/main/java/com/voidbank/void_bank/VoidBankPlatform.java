package com.voidbank.void_bank;

import com.voidbank.void_bank.data.IVoidBankConfig;
import com.voidbank.void_bank.data.PlayerDebtData;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public class VoidBankPlatform {
    private static PlatformDelegate delegate;

    public static void setDelegate(PlatformDelegate delegate) {
        VoidBankPlatform.delegate = delegate;
    }

    public static PlayerDebtData getDebtData(Player player) {
        return delegate.getDebtData(player);
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload packet) {
        delegate.sendToPlayer(player, packet);
    }

    public static void sendToServer(CustomPacketPayload packet) {
        delegate.sendToServer(packet);
    }

    public static IVoidBankConfig getConfig() {
        return delegate.getConfig();
    }

    public interface PlatformDelegate {
        PlayerDebtData getDebtData(Player player);
        void sendToPlayer(ServerPlayer player, CustomPacketPayload packet);
        void sendToServer(CustomPacketPayload packet);
        IVoidBankConfig getConfig();
    }
}
