package com.voidbank.void_bank;

import com.voidbank.void_bank.attachment.ModAttachments;
import com.voidbank.void_bank.bank.PenaltyManager;
import com.voidbank.void_bank.data.VoidBankConfig;
import com.voidbank.void_bank.item.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(VoidBank.MODID)
public class VoidBank {
    public static final String MODID = "void_bank";
    public static final Logger LOGGER = LoggerFactory.getLogger("Void Bank");

    public VoidBank(IEventBus modEventBus, ModContainer container) {
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        NeoForge.EVENT_BUS.register(this);

        // Register server config (synced to clients, per-world overrideable)
        container.registerConfig(ModConfig.Type.SERVER, VoidBankConfig.SPEC);
        // Register built-in config screen so values are editable in-game via Mods menu
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        LOGGER.info("Void Bank initialized - craft a Void Bank Ledger to access the banking interface");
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
