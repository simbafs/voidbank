package com.voidbank.void_bank.bank;

import com.voidbank.void_bank.data.VoidBankConfig;

public class InterestCalculator {

    public static int getTierIndex(double dsScore) {
        var c = VoidBankConfig.INSTANCE;
        if (dsScore <= c.baseRateThreshold2.get()) return 0;
        if (dsScore <= c.baseRateThreshold3.get()) return 1;
        if (dsScore <= c.baseRateThreshold4.get()) return 2;
        return 3;
    }

    public static double getBaseRate(double dsScore) {
        // Continuous interpolation between tier boundaries so every DS produces
        // a unique rate, rather than flattening items into 4 discrete buckets.
        var c = VoidBankConfig.INSTANCE;
        double t1 = c.baseRateThreshold2.get(); // 10
        double t2 = c.baseRateThreshold3.get(); // 50
        double t3 = c.baseRateThreshold4.get(); // 200
        double r1 = c.baseRateTier1.get();       // 0.003
        double r2 = c.baseRateTier2.get();       // 0.0045
        double r3 = c.baseRateTier3.get();       // 0.007
        double r4 = c.baseRateTier4.get();       // 0.01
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
        var c = VoidBankConfig.INSTANCE;
        double t = (days - 1) / ((double)c.maxBorrowDays.get() - 1);
        return baseRate * (1.0 + c.rateDurationSlope.get() * t);
    }

    public static double getServiceFeeForTier(int tier) {
        var c = VoidBankConfig.INSTANCE;
        return switch (tier) {
            case 0 -> c.serviceFeeTier1.get();
            case 1 -> c.serviceFeeTier2.get();
            case 2 -> c.serviceFeeTier3.get();
            default -> c.serviceFeeTier4.get();
        };
    }

    public static double getCostCapForTier(int tier) {
        var c = VoidBankConfig.INSTANCE;
        return switch (tier) {
            case 0 -> c.interestCapTier1.get();
            case 1 -> c.interestCapTier2.get();
            case 2 -> c.interestCapTier3.get();
            default -> c.interestCapTier4.get();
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
        int max = maxStackSize * VoidBankConfig.INSTANCE.maxBorrowStacks.get();
        return new int[]{max, max, max};
    }

    public static int getPenaltyXP(double dsScore, int penaltyItems) {
        return (int) Math.ceil(dsScore * penaltyItems * VoidBankConfig.INSTANCE.penaltyXPMultiplier.get());
    }

    public static double[][] getExtensionOptions() {
        var list = VoidBankConfig.INSTANCE.extensionOptions.get();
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
        var c = VoidBankConfig.INSTANCE;
        return (int) Math.max(c.extensionMinXP.get(), dsScore * c.extensionXPMult.get() * xpBase);
    }

    public static int getFractionalDebtXP(double dsScore, double fractionalValue) {
        return (int) Math.ceil(Math.max(0, fractionalValue) * dsScore
                * VoidBankConfig.INSTANCE.fractionalDebtXPMultiplier.get());
    }
}
