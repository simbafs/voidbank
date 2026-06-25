package com.voidbank.void_bank.neoforge;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.VoidBankPlatform;
import com.voidbank.void_bank.data.IVoidBankConfig;
import com.voidbank.void_bank.data.PlayerDebtData;
import com.voidbank.void_bank.neoforge.config.NeoForgeConfig;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.fml.config.ModConfig;

@Mod(VoidBank.MODID)
public class VoidBankNeoForge implements VoidBankPlatform.PlatformDelegate {

    public VoidBankNeoForge(IEventBus modEventBus, ModContainer container) {
        VoidBankPlatform.setDelegate(this);

        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        com.voidbank.void_bank.item.ModItems.ITEMS.register(modEventBus);

        container.registerConfig(ModConfig.Type.SERVER, NeoForgeConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        NeoForge.EVENT_BUS.register(this);

        VoidBank.init();
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        VoidBank.onServerTick(event.getServer());
    }

    @Override
    public PlayerDebtData getDebtData(Player player) {
        return player.getData(ModAttachments.PLAYER_DEBT);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload packet) {
        PacketDistributor.sendToPlayer(player, packet);
    }

    @Override
    public void sendToServer(CustomPacketPayload packet) {
        PacketDistributor.sendToServer(packet);
    }

    @Override
    public IVoidBankConfig getConfig() {
        return NeoForgeConfig.WRAPPER;
    }
}
