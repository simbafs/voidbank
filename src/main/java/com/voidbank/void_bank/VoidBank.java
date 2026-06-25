package com.voidbank.void_bank;

import com.voidbank.void_bank.bank.PenaltyManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VoidBank {
    public static final String MODID = "void_bank";
    public static final Logger LOGGER = LoggerFactory.getLogger("Void Bank");

    public static void init() {
        LOGGER.info("Void Bank initialized - craft a Void Bank Ledger to access the banking interface");
    }

    public static void onServerTick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            var debtData = VoidBankPlatform.getDebtData(player);

            if (!debtData.getLoans().isEmpty()) {
                PenaltyManager.applyPenalty(player, debtData, player.serverLevel().getGameTime());
            } else if (debtData.hasPenalty()) {
                PenaltyManager.clearPenalty(player, debtData);
            }
        }
    }
}
