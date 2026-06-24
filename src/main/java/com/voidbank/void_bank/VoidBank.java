package com.voidbank.void_bank;

import com.voidbank.void_bank.attachment.ModAttachments;
import com.voidbank.void_bank.bank.DifficultyScorer;
import com.voidbank.void_bank.bank.PenaltyManager;
import com.voidbank.void_bank.bank.SurvivalDetector;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(VoidBank.MODID)
public class VoidBank {
    public static final String MODID = "void_bank";
    public static final Logger LOGGER = LoggerFactory.getLogger("Void Bank");

    public VoidBank(IEventBus modEventBus) {
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        NeoForge.EVENT_BUS.register(this);
        LOGGER.info("Void Bank initialized - press B to open the banking interface");
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            var debtData = player.getData(ModAttachments.PLAYER_DEBT);

            if (!debtData.getLoans().isEmpty()) {
                PenaltyManager.applyPenalty(player, debtData, player.serverLevel().getGameTime());
            } else if (debtData.hasPenalty()) {
                PenaltyManager.clearPenalty(player, debtData);
            }
        }
    }
}
