package com.voidbank.void_bank.bank;

import com.voidbank.void_bank.data.PlayerDebtData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Random;

public class PenaltyManager {
    private static final Random random = new Random();

    public enum PenaltyLevel {
        NONE(0, 100),
        LIGHT(1, 500),
        MEDIUM(2, 2000),
        HEAVY(3, Integer.MAX_VALUE);

        private final int level;
        private final int dsThreshold;

        PenaltyLevel(int level, int dsThreshold) {
            this.level = level;
            this.dsThreshold = dsThreshold;
        }

        public static PenaltyLevel fromDS(double totalDS) {
            for (PenaltyLevel p : values()) {
                if (totalDS < p.dsThreshold) return p;
            }
            return HEAVY;
        }
    }

    public static void applyPenalty(ServerPlayer player, PlayerDebtData debtData, long currentGameTime) {
        if (debtData.getLoans().isEmpty()) {
            clearPenalty(player, debtData);
            return;
        }

        PenaltyLevel level = PenaltyLevel.fromDS(debtData.getTotalDebtDS());
        if (level == PenaltyLevel.NONE) {
            clearPenalty(player, debtData);
            return;
        }

        debtData.setPenalty(true);
        debtData.setPenaltyLevel(level.level);

        ServerLevel level_w = player.serverLevel();

        switch (level) {
            case LIGHT -> {
                // Void Mark: purple particles, block positive effects
                if (player.tickCount % 10 == 0) {
                    level_w.sendParticles(ParticleTypes.PORTAL,
                            player.getX(), player.getY() + 1.0, player.getZ(),
                            5, 0.3, 0.5, 0.3, 0.02);
                }
                // Remove positive effects (regeneration, strength, speed, etc.)
                player.getActiveEffects().removeIf(effect -> effect.getEffect().value().isBeneficial());
            }
            case MEDIUM -> {
                // Void Weight: Slowness I, Mining Fatigue I, random inventory item destruction
                applyPersistentEffect(player, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 0, false, false));
                applyPersistentEffect(player, new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 0, false, false));

                // Random slot deletion every game day (24000 ticks)
                if (player.tickCount % 24000 == 0) {
                    int slot = random.nextInt(player.getInventory().items.size());
                    var stack = player.getInventory().items.get(slot);
                    if (!stack.isEmpty()) {
                        stack.shrink(1);
                    }
                }
            }
            case HEAVY -> {
                // Void Hunt: Max HP reduced by 50%, severe effects
                applyPersistentEffect(player, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1, false, false));
                applyPersistentEffect(player, new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 2, false, false));
                applyPersistentEffect(player, new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, false));

                // Reduce max health to 50% - set base attribute
                var maxHealthAttr = player.getAttribute(Attributes.MAX_HEALTH);
                if (maxHealthAttr != null && maxHealthAttr.getBaseValue() > 10.0) {
                    maxHealthAttr.setBaseValue(10.0);
                }

                // Weekly inventory devastation
                if (player.tickCount % 168000 == 0) {
                    for (int i = 0; i < 5; i++) {
                        int slot = random.nextInt(player.getInventory().items.size());
                        var stack = player.getInventory().items.get(slot);
                        if (!stack.isEmpty()) {
                            stack.setCount(0);
                        }
                    }
                }
            }
        }
    }

    private static void applyPersistentEffect(ServerPlayer player, MobEffectInstance effect) {
        MobEffectInstance existing = player.getEffect(effect.getEffect());
        if (existing == null || existing.getDuration() < 100) {
            player.addEffect(effect);
        }
    }

    public static void clearPenalty(ServerPlayer player, PlayerDebtData debtData) {
        if (!debtData.hasPenalty()) return;

        debtData.setPenalty(false);
        debtData.setPenaltyLevel(0);

        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.DIG_SLOWDOWN);
        player.removeEffect(MobEffects.WEAKNESS);

        var maxHealthAttr = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealthAttr != null && maxHealthAttr.getBaseValue() < 20.0) {
            maxHealthAttr.setBaseValue(20.0);
        }
    }
}
