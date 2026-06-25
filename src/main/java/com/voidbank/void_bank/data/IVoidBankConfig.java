package com.voidbank.void_bank.data;

import java.util.List;

public interface IVoidBankConfig {
    // Economy
    int getBaseRateThreshold2();
    double getBaseRateTier1();
    int getBaseRateThreshold3();
    double getBaseRateTier2();
    int getBaseRateThreshold4();
    double getBaseRateTier3();
    double getBaseRateTier4();
    double getServiceFeeTier1();
    double getServiceFeeTier2();
    double getServiceFeeTier3();
    double getServiceFeeTier4();
    double getInterestCapTier1();
    double getInterestCapTier2();
    double getInterestCapTier3();
    double getInterestCapTier4();
    double getRateDurationSlope();
    double getDurabilityReturnThreshold();
    double getDurabilityDepreciationMultiplier();
    double getFractionalDebtXPMultiplier();
    int getMaxBorrowStacks();
    int getPenaltyGraceDays();
    double getPenaltyXPMultiplier();

    // Extension
    List<Double> getExtensionOptions();
    double getExtensionXPMult();
    int getExtensionMinXP();

    // Difficulty
    double getDsWood();
    double getDsStone();
    double getDsIron();
    double getDsDiamond();
    double getDsNetherite();
    double getDsSmeltCost();
    double getDsSmithCost();
    double getDsCutCost();
    double getDsCraftMult();
    double getDsDefault();
    double getDsCycle();

    // Penalties
    int getPenLightThresh();
    int getPenMediumThresh();
    int getPenHeavyThresh();
    int getPenEffectDuration();
    int getPenDeleteInterval();
    int getPenDevastateInterval();
    int getPenDevastateSlots();
    double getPenMaxHealth();

    // Limits
    int getMaxBorrowDays();
    int getDefaultBorrowDays();
    int getMinSearchChars();
}
