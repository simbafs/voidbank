package com.voidbank.void_bank.bank;

import com.voidbank.void_bank.data.IVoidBankConfig;
import com.voidbank.void_bank.VoidBankPlatform;

public class InterestCalculator {

    public static int getTierIndex(double dsScore) {
        var cfg = VoidBankPlatform.getConfig();
        if (dsScore <= cfg.getBaseRateThreshold2()) return 0;
        if (dsScore <= cfg.getBaseRateThreshold3()) return 1;
        if (dsScore <= cfg.getBaseRateThreshold4()) return 2;
        return 3;
    }

    public static double getBaseRate(double dsScore) {
        // Continuous interpolation between tier boundaries so every DS produces
        // a unique rate, rather than flattening items into 4 discrete buckets.
        var cfg = VoidBankPlatform.getConfig();
        double t1 = cfg.getBaseRateThreshold2(); // 10
        double t2 = cfg.getBaseRateThreshold3(); // 50
        double t3 = cfg.getBaseRateThreshold4(); // 200
        double r1 = cfg.getBaseRateTier1();       // 0.003
        double r2 = cfg.getBaseRateTier2();       // 0.0045
        double r3 = cfg.getBaseRateTier3();       // 0.007
        double r4 = cfg.getBaseRateTier4();       // 0.01
        if (dsScore <= 1.0) return r1;
        if (dsScore >= t3) return r4;
        if (dsScore <= t1) return r1 + (r2 - r1) * (dsScore - 1.0) / (t1 - 1.0);
        if (dsScore <= t2) return r2 + (r3 - r2) * (dsScore - t1) / (t2 - t1);
        return r3 + (r4 - r3) * (dsScore - t2) / (t3 - t2);
    }

    public static double calculateRate(double baseRate, int days) {
        // Previous behavior used a steep slope (2.2x) that made long loans 8x more expensive.
        // Restored mild duration multiplier so longer terms are still slightly costlier per day,
        // but without the explosive compound interest of old versions.
        var cfg = VoidBankPlatform.getConfig();
        double t = (days - 1) / ((double)cfg.getMaxBorrowDays() - 1);
        return baseRate * (1.0 + cfg.getRateDurationSlope() * t);
    }

    public static double getServiceFeeForTier(int tier) {
        var cfg = VoidBankPlatform.getConfig();
        return switch (tier) {
            case 0 -> cfg.getServiceFeeTier1();
            case 1 -> cfg.getServiceFeeTier2();
            case 2 -> cfg.getServiceFeeTier3();
            default -> cfg.getServiceFeeTier4();
        };
    }

    public static double getCostCapForTier(int tier) {
        var cfg = VoidBankPlatform.getConfig();
        return switch (tier) {
            case 0 -> cfg.getInterestCapTier1();
            case 1 -> cfg.getInterestCapTier2();
            case 2 -> cfg.getInterestCapTier3();
            default -> cfg.getInterestCapTier4();
        };
    }

    /**
     * Calculates the extra cost ratio for a loan.
     * Uses DS-based tier indexing so service fee, daily rate, and cost cap all
     * scale correctly with the item's rarity (DS score).
     */
    public static double calculateExtraCostRatio(int tier, double dailyRate, double daysElapsed) {
        // Previous behavior charged pure compound interest. New behavior charges a flat service fee plus
        // linear daily rent, then clamps the total extra cost so very old debts stay repayable.
        double raw = getServiceFeeForTier(tier) + dailyRate * Math.max(0, daysElapsed);
        return Math.min(getCostCapForTier(tier), raw);
    }

    public static int[] getMaxBorrowAmounts(int maxStackSize) {
        int max = maxStackSize * VoidBankPlatform.getConfig().getMaxBorrowStacks();
        return new int[]{max, max, max};
    }

    public static int getPenaltyXP(double dsScore, int penaltyItems) {
        return (int) Math.ceil(dsScore * penaltyItems * VoidBankPlatform.getConfig().getPenaltyXPMultiplier());
    }

    public static double[][] getExtensionOptions() {
        var list = VoidBankPlatform.getConfig().getExtensionOptions();
        int count = list.size() / 3;
        double[][] opts = new double[count][3];
        for (int i = 0; i < count; i++) {
            opts[i][0] = list.get(i * 3);
            opts[i][1] = list.get(i * 3 + 1);
            opts[i][2] = list.get(i * 3 + 2);
        }
        return opts;
    }

    public static int getExtensionXPCost(double dsScore, double xpBase) {
        var cfg = VoidBankPlatform.getConfig();
        return (int) Math.max(cfg.getExtensionMinXP(), dsScore * cfg.getExtensionXPMult() * xpBase);
    }

    public static int getFractionalDebtXP(double dsScore, double fractionalValue) {
        return (int) Math.ceil(Math.max(0, fractionalValue) * dsScore
                * VoidBankPlatform.getConfig().getFractionalDebtXPMultiplier());
    }
}
