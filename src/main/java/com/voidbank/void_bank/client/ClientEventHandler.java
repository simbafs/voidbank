package com.voidbank.void_bank.client;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.client.screen.VoidBankScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.util.Lazy;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = VoidBank.MODID, value = Dist.CLIENT)
public class ClientEventHandler {
    public static final Lazy<KeyMapping> OPEN_BANK_KEY = Lazy.of(() ->
            new KeyMapping(
                    "key.void_bank.open",
                    GLFW.GLFW_KEY_B,
                    "key.categories.void_bank"
            )
    );

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_BANK_KEY.get());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (OPEN_BANK_KEY.get().consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.screen == null) {
                mc.setScreen(new VoidBankScreen());
            }
        }
    }
}
