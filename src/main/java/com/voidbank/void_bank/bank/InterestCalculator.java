package com.voidbank.void_bank.bank;

import com.voidbank.void_bank.data.LoanRecord;

public class InterestCalculator {

    public static int calculateTotalDue(LoanRecord loan, long currentGameTime) {
        double days = (currentGameTime - loan.getBorrowGameTime()) / 24000.0;
        return (int) Math.ceil(loan.getCount() * Math.pow(1.0 + loan.getDailyRate(), days));
    }

    public static double getDeadlineDays(LoanRecord.LoanPlan plan) {
        return switch (plan) {
            case SHORT_TERM -> 3.0;
            case MEDIUM_TERM -> 7.0;
            case LONG_TERM -> 14.0;
        };
    }

    public static double[] getLoanRates(double dsScore) {
        double baseRate;
        if (dsScore <= 10) {
            baseRate = 0.02;
        } else if (dsScore <= 50) {
            baseRate = 0.05;
        } else if (dsScore <= 200) {
            baseRate = 0.10;
        } else {
            baseRate = 0.20;
        }

        double shortRate = baseRate * 2.0;
        double mediumRate = baseRate;
        double longRate = baseRate * 0.6;

        return new double[]{shortRate, mediumRate, longRate};
    }

    /** 9 stacks of the item, independent of DS. DS only affects rate. */
    public static int[] getMaxBorrowAmounts(int maxStackSize) {
        int max = maxStackSize * 9;
        return new int[]{max, max, max};
    }

    /**
     * Extension options: {extraDays, rateMultiplier, xpCostFactor}
     * Returns array of [option0, option1, option2] where each is {days, multiplier, xpBase}
     */
    public static double[][] getExtensionOptions() {
        return new double[][]{
                {3.0, 1.5, 5.0},   // +3d, rate ×1.5, 5 XP base
                {7.0, 2.0, 12.0},  // +7d, rate ×2.0, 12 XP base
                {14.0, 2.5, 25.0}, // +14d, rate ×2.5, 25 XP base
        };
    }

    public static int getExtensionXPCost(double dsScore, double xpBase) {
        return (int) Math.max(1, dsScore * 0.05 * xpBase);
    }

    public static int getSubstituteCost(int totalDue, ItemValue itemValue) {
        double premiumRate = 2.0;
        return (int) Math.ceil(totalDue * premiumRate / getItemValueScore(itemValue));
    }

    public enum ItemValue {
        EMERALD_BLOCK(50),
        DIAMOND_BLOCK(200),
        NETHER_STAR(500);

        private final int value;

        ItemValue(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    public static int getItemValueScore(ItemValue itemValue) {
        return itemValue.getValue();
    }
}
