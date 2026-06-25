package com.voidbank.void_bank.bank;

import com.voidbank.void_bank.data.VoidBankConfig;

public class InterestCalculator {

    public static double getBaseRate(double dsScore) {
        var c = VoidBankConfig.INSTANCE;
        if (dsScore <= c.baseRateThreshold2.get()) return c.baseRateTier1.get();
        if (dsScore <= c.baseRateThreshold3.get()) return c.baseRateTier2.get();
        if (dsScore <= c.baseRateThreshold4.get()) return c.baseRateTier3.get();
        return c.baseRateTier4.get();
    }

    public static double calculateRate(double baseRate, int days) {
        // Previous behavior increased the daily rate with the chosen duration and then compounded it in
        // LoanRecord, which made long loans explode. New behavior keeps a transparent per-day linear rate;
        // the duration cost is applied as fee + dailyRate * elapsedDays when calculating repayment.
        return baseRate;
    }

    public static double getServiceFee(double baseRate) {
        var c = VoidBankConfig.INSTANCE;
        if (baseRate <= c.baseRateTier1.get()) return c.serviceFeeTier1.get();
        if (baseRate <= c.baseRateTier2.get()) return c.serviceFeeTier2.get();
        if (baseRate <= c.baseRateTier3.get()) return c.serviceFeeTier3.get();
        return c.serviceFeeTier4.get();
    }

    public static double getCostCap(double baseRate) {
        var c = VoidBankConfig.INSTANCE;
        if (baseRate <= c.baseRateTier1.get()) return c.interestCapTier1.get();
        if (baseRate <= c.baseRateTier2.get()) return c.interestCapTier2.get();
        if (baseRate <= c.baseRateTier3.get()) return c.interestCapTier3.get();
        return c.interestCapTier4.get();
    }

    public static double calculateExtraCostRatio(double baseRate, double dailyRate, double daysElapsed) {
        // Previous behavior charged pure compound interest. New behavior charges a flat service fee plus
        // linear daily rent, then clamps the total extra cost so very old debts stay repayable.
        double raw = getServiceFee(baseRate) + dailyRate * Math.max(0, daysElapsed);
        return Math.min(getCostCap(baseRate), raw);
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
