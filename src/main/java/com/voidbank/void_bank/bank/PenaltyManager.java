package com.voidbank.void_bank.bank;

import com.voidbank.void_bank.data.PlayerDebtData;
import com.voidbank.void_bank.data.IVoidBankConfig;
import com.voidbank.void_bank.VoidBankPlatform;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Random;

public class PenaltyManager {
    private static final Random random = new Random();

    public enum PenaltyLevel { NONE, LIGHT, MEDIUM, HEAVY }

    public static PenaltyLevel getPenaltyLevel(double totalDS) {
        var cfg = VoidBankPlatform.getConfig();
        if (totalDS < cfg.getPenLightThresh()) return PenaltyLevel.NONE;
        if (totalDS < cfg.getPenMediumThresh()) return PenaltyLevel.LIGHT;
        if (totalDS < cfg.getPenHeavyThresh()) return PenaltyLevel.MEDIUM;
        return PenaltyLevel.HEAVY;
    }

    public static void applyPenalty(ServerPlayer player, PlayerDebtData debtData, long currentGameTime) {
        if (debtData.getLoans().isEmpty()) { clearPenalty(player, debtData); return; }

        PenaltyLevel level = getPenaltyLevel(debtData.getTotalDebtDS());
        if (level == PenaltyLevel.NONE) { clearPenalty(player, debtData); return; }

        debtData.setPenalty(true);
        debtData.setPenaltyLevel(level.ordinal());

        ServerLevel serverLevel = player.serverLevel();
        var cfg = VoidBankPlatform.getConfig();
        int dur = cfg.getPenEffectDuration();

        switch (level) {
            case LIGHT -> {
                if (player.tickCount % 10 == 0)
                    serverLevel.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY()+1.0, player.getZ(),
                            5, 0.3, 0.5, 0.3, 0.02);
                player.getActiveEffects().removeIf(e -> e.getEffect().value().isBeneficial());
            }
            case MEDIUM -> {
                applyEffect(player, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 0, false, false));
                applyEffect(player, new MobEffectInstance(MobEffects.DIG_SLOWDOWN, dur, 0, false, false));
                if (player.tickCount % cfg.getPenDeleteInterval() == 0) {
                    int slot = random.nextInt(player.getInventory().items.size());
                    var stack = player.getInventory().items.get(slot);
                    if (!stack.isEmpty()) stack.shrink(1);
                }
            }
            case HEAVY -> {
                applyEffect(player, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 1, false, false));
                applyEffect(player, new MobEffectInstance(MobEffects.DIG_SLOWDOWN, dur, 2, false, false));
                applyEffect(player, new MobEffectInstance(MobEffects.WEAKNESS, dur, 0, false, false));
                var attr = player.getAttribute(Attributes.MAX_HEALTH);
                double reduced = cfg.getPenMaxHealth();
                if (attr != null && attr.getBaseValue() > reduced) attr.setBaseValue(reduced);
                if (player.tickCount % cfg.getPenDevastateInterval() == 0) {
                    for (int i = 0; i < cfg.getPenDevastateSlots(); i++) {
                        int slot = random.nextInt(player.getInventory().items.size());
                        var stack = player.getInventory().items.get(slot);
                        if (!stack.isEmpty()) stack.setCount(0);
                    }
                }
            }
        }
    }

    private static void applyEffect(ServerPlayer player, MobEffectInstance effect) {
        var existing = player.getEffect(effect.getEffect());
        if (existing == null || existing.getDuration() < 100) player.addEffect(effect);
    }

    public static void clearPenalty(ServerPlayer player, PlayerDebtData debtData) {
        if (!debtData.hasPenalty()) return;
        debtData.setPenalty(false);
        debtData.setPenaltyLevel(0);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.DIG_SLOWDOWN);
        player.removeEffect(MobEffects.WEAKNESS);
        var attr = player.getAttribute(Attributes.MAX_HEALTH);
        if (attr != null && attr.getBaseValue() < 20.0) attr.setBaseValue(20.0);
    }
}
