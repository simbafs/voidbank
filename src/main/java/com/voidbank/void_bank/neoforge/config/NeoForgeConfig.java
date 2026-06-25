package com.voidbank.void_bank.neoforge.config;

import com.voidbank.void_bank.data.IVoidBankConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.Arrays;
import java.util.List;

public class NeoForgeConfig {
    public static final ModConfigSpec SPEC;
    public static final NeoForgeConfig INSTANCE;
    public static final IVoidBankConfig WRAPPER;

    public final ModConfigSpec.IntValue baseRateThreshold2;
    public final ModConfigSpec.DoubleValue baseRateTier1;
    public final ModConfigSpec.IntValue baseRateThreshold3;
    public final ModConfigSpec.DoubleValue baseRateTier2;
    public final ModConfigSpec.IntValue baseRateThreshold4;
    public final ModConfigSpec.DoubleValue baseRateTier3;
    public final ModConfigSpec.DoubleValue baseRateTier4;
    public final ModConfigSpec.DoubleValue serviceFeeTier1;
    public final ModConfigSpec.DoubleValue serviceFeeTier2;
    public final ModConfigSpec.DoubleValue serviceFeeTier3;
    public final ModConfigSpec.DoubleValue serviceFeeTier4;
    public final ModConfigSpec.DoubleValue interestCapTier1;
    public final ModConfigSpec.DoubleValue interestCapTier2;
    public final ModConfigSpec.DoubleValue interestCapTier3;
    public final ModConfigSpec.DoubleValue interestCapTier4;
    public final ModConfigSpec.DoubleValue rateDurationSlope;
    public final ModConfigSpec.DoubleValue durabilityReturnThreshold;
    public final ModConfigSpec.DoubleValue durabilityDepreciationMultiplier;
    public final ModConfigSpec.DoubleValue fractionalDebtXPMultiplier;
    public final ModConfigSpec.IntValue maxBorrowStacks;
    public final ModConfigSpec.IntValue penaltyGraceDays;
    public final ModConfigSpec.DoubleValue penaltyXPMultiplier;
    public final ModConfigSpec.ConfigValue<List<? extends Double>> extensionOptions;
    public final ModConfigSpec.DoubleValue extensionXPMult;
    public final ModConfigSpec.IntValue extensionMinXP;
    public final ModConfigSpec.DoubleValue dsWood;
    public final ModConfigSpec.DoubleValue dsStone;
    public final ModConfigSpec.DoubleValue dsIron;
    public final ModConfigSpec.DoubleValue dsDiamond;
    public final ModConfigSpec.DoubleValue dsNetherite;
    public final ModConfigSpec.DoubleValue dsSmeltCost;
    public final ModConfigSpec.DoubleValue dsSmithCost;
    public final ModConfigSpec.DoubleValue dsCutCost;
    public final ModConfigSpec.DoubleValue dsCraftMult;
    public final ModConfigSpec.DoubleValue dsDefault;
    public final ModConfigSpec.DoubleValue dsCycle;
    public final ModConfigSpec.IntValue penLightThresh;
    public final ModConfigSpec.IntValue penMediumThresh;
    public final ModConfigSpec.IntValue penHeavyThresh;
    public final ModConfigSpec.IntValue penEffectDuration;
    public final ModConfigSpec.IntValue penDeleteInterval;
    public final ModConfigSpec.IntValue penDevastateInterval;
    public final ModConfigSpec.IntValue penDevastateSlots;
    public final ModConfigSpec.DoubleValue penMaxHealth;
    public final ModConfigSpec.IntValue maxBorrowDays;
    public final ModConfigSpec.IntValue defaultBorrowDays;
    public final ModConfigSpec.IntValue minSearchChars;

    static {
        Pair<NeoForgeConfig, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(NeoForgeConfig::new);
        INSTANCE = pair.getLeft();
        SPEC = pair.getRight();
        WRAPPER = new ConfigWrapper(INSTANCE);
    }

    private NeoForgeConfig(ModConfigSpec.Builder b) {
        b.push("Economy");
        baseRateThreshold2 = b.translation("void_bank.config.base_rate_threshold_2")
                .defineInRange("baseRateThreshold2", 10, 1, 10000);
        baseRateTier1 = b.translation("void_bank.config.base_rate_tier_1")
                .defineInRange("baseRateTier1", 0.003, 0.0, 1.0);
        baseRateThreshold3 = b.translation("void_bank.config.base_rate_threshold_3")
                .defineInRange("baseRateThreshold3", 50, 1, 10000);
        baseRateTier2 = b.translation("void_bank.config.base_rate_tier_2")
                .defineInRange("baseRateTier2", 0.0045, 0.0, 1.0);
        baseRateThreshold4 = b.translation("void_bank.config.base_rate_threshold_4")
                .defineInRange("baseRateThreshold4", 200, 1, 10000);
        baseRateTier3 = b.translation("void_bank.config.base_rate_tier_3")
                .defineInRange("baseRateTier3", 0.007, 0.0, 1.0);
        baseRateTier4 = b.translation("void_bank.config.base_rate_tier_4")
                .defineInRange("baseRateTier4", 0.01, 0.0, 1.0);
        rateDurationSlope = b.translation("void_bank.config.rate_duration_slope")
                .defineInRange("rateDurationSlope", 0.5, 0.0, 5.0);
        serviceFeeTier1 = b.translation("void_bank.config.service_fee_tier_1")
                .defineInRange("serviceFeeTier1", 0.06, 0.0, 10.0);
        serviceFeeTier2 = b.translation("void_bank.config.service_fee_tier_2")
                .defineInRange("serviceFeeTier2", 0.08, 0.0, 10.0);
        serviceFeeTier3 = b.translation("void_bank.config.service_fee_tier_3")
                .defineInRange("serviceFeeTier3", 0.10, 0.0, 10.0);
        serviceFeeTier4 = b.translation("void_bank.config.service_fee_tier_4")
                .defineInRange("serviceFeeTier4", 0.15, 0.0, 10.0);
        interestCapTier1 = b.translation("void_bank.config.interest_cap_tier_1")
                .defineInRange("interestCapTier1", 0.50, 0.0, 10.0);
        interestCapTier2 = b.translation("void_bank.config.interest_cap_tier_2")
                .defineInRange("interestCapTier2", 0.75, 0.0, 10.0);
        interestCapTier3 = b.translation("void_bank.config.interest_cap_tier_3")
                .defineInRange("interestCapTier3", 1.00, 0.0, 10.0);
        interestCapTier4 = b.translation("void_bank.config.interest_cap_tier_4")
                .defineInRange("interestCapTier4", 1.50, 0.0, 10.0);
        durabilityReturnThreshold = b.translation("void_bank.config.durability_return_threshold")
                .defineInRange("durabilityReturnThreshold", 0.90, 0.0, 1.0);
        durabilityDepreciationMultiplier = b.translation("void_bank.config.durability_depreciation_multiplier")
                .defineInRange("durabilityDepreciationMultiplier", 1.5, 0.0, 10.0);
        fractionalDebtXPMultiplier = b.translation("void_bank.config.fractional_debt_xp_multiplier")
                .defineInRange("fractionalDebtXPMultiplier", 1.0, 0.0, 100.0);
        maxBorrowStacks = b.translation("void_bank.config.max_borrow_stacks")
                .defineInRange("maxBorrowStacks", 9, 1, 54);
        penaltyGraceDays = b.translation("void_bank.config.penalty_grace_days")
                .defineInRange("penaltyGraceDays", 3, 0, 99);
        penaltyXPMultiplier = b.translation("void_bank.config.penalty_xp_multiplier")
                .defineInRange("penaltyXPMultiplier", 0.5, 0.0, 100.0);
        b.pop();

        b.push("Extension");
        extensionOptions = b.translation("void_bank.config.extension_options")
                .defineList("extensionOptions", Arrays.asList(3.0, 1.1, 5.0, 7.0, 1.2, 12.0, 14.0, 1.35, 25.0),
                        e -> e instanceof Double);
        extensionXPMult = b.translation("void_bank.config.extension_xp_mult")
                .defineInRange("extensionXPMult", 0.05, 0.0, 1.0);
        extensionMinXP = b.translation("void_bank.config.extension_min_xp")
                .defineInRange("extensionMinXP", 1, 1, 10000);
        b.pop();

        b.push("Difficulty");
        dsWood = b.translation("void_bank.config.ds_wood")
                .defineInRange("dsWood", 1.0, 0.0, 1000.0);
        dsStone = b.translation("void_bank.config.ds_stone")
                .defineInRange("dsStone", 5.0, 0.0, 1000.0);
        dsIron = b.translation("void_bank.config.ds_iron")
                .defineInRange("dsIron", 15.0, 0.0, 1000.0);
        dsDiamond = b.translation("void_bank.config.ds_diamond")
                .defineInRange("dsDiamond", 50.0, 0.0, 1000.0);
        dsNetherite = b.translation("void_bank.config.ds_netherite")
                .defineInRange("dsNetherite", 200.0, 0.0, 1000.0);
        dsSmeltCost = b.translation("void_bank.config.ds_smelting")
                .defineInRange("dsSmeltCost", 10.0, 0.0, 1000.0);
        dsSmithCost = b.translation("void_bank.config.ds_smithing")
                .defineInRange("dsSmithCost", 50.0, 0.0, 1000.0);
        dsCutCost = b.translation("void_bank.config.ds_stonecutter")
                .defineInRange("dsCutCost", 5.0, 0.0, 1000.0);
        dsCraftMult = b.translation("void_bank.config.ds_craft_mult")
                .defineInRange("dsCraftMult", 2.0, 0.0, 100.0);
        dsDefault = b.translation("void_bank.config.ds_default")
                .defineInRange("dsDefault", 20.0, 0.0, 1000.0);
        dsCycle = b.translation("void_bank.config.ds_cycle")
                .defineInRange("dsCycle", 50.0, 0.0, 1000.0);
        b.pop();

        b.push("Penalties");
        penLightThresh = b.translation("void_bank.config.pen_light_threshold")
                .defineInRange("penLightThresh", 100, 1, 100000);
        penMediumThresh = b.translation("void_bank.config.pen_medium_threshold")
                .defineInRange("penMediumThresh", 500, 1, 100000);
        penHeavyThresh = b.translation("void_bank.config.pen_heavy_threshold")
                .defineInRange("penHeavyThresh", 2000, 1, 100000);
        penEffectDuration = b.translation("void_bank.config.pen_effect_duration")
                .defineInRange("penEffectDuration", 200, 20, 72000);
        penDeleteInterval = b.translation("void_bank.config.pen_delete_interval")
                .defineInRange("penDeleteInterval", 24000, 100, 720000);
        penDevastateInterval = b.translation("void_bank.config.pen_devastate_interval")
                .defineInRange("penDevastateInterval", 168000, 100, 720000);
        penDevastateSlots = b.translation("void_bank.config.pen_devastate_slots")
                .defineInRange("penDevastateSlots", 5, 1, 36);
        penMaxHealth = b.translation("void_bank.config.pen_max_health")
                .defineInRange("penMaxHealth", 10.0, 1.0, 20.0);
        b.pop();

        b.push("Limits");
        maxBorrowDays = b.translation("void_bank.config.max_borrow_days")
                .defineInRange("maxBorrowDays", 99, 1, 365);
        defaultBorrowDays = b.translation("void_bank.config.default_borrow_days")
                .defineInRange("defaultBorrowDays", 7, 1, 99);
        minSearchChars = b.translation("void_bank.config.min_search_chars")
                .defineInRange("minSearchChars", 2, 1, 5);
        b.pop();
    }

    private static class ConfigWrapper implements IVoidBankConfig {
        private final NeoForgeConfig cfg;
        ConfigWrapper(NeoForgeConfig cfg) { this.cfg = cfg; }

        public int getBaseRateThreshold2() { return cfg.baseRateThreshold2.get(); }
        public double getBaseRateTier1() { return cfg.baseRateTier1.get(); }
        public int getBaseRateThreshold3() { return cfg.baseRateThreshold3.get(); }
        public double getBaseRateTier2() { return cfg.baseRateTier2.get(); }
        public int getBaseRateThreshold4() { return cfg.baseRateThreshold4.get(); }
        public double getBaseRateTier3() { return cfg.baseRateTier3.get(); }
        public double getBaseRateTier4() { return cfg.baseRateTier4.get(); }
        public double getServiceFeeTier1() { return cfg.serviceFeeTier1.get(); }
        public double getServiceFeeTier2() { return cfg.serviceFeeTier2.get(); }
        public double getServiceFeeTier3() { return cfg.serviceFeeTier3.get(); }
        public double getServiceFeeTier4() { return cfg.serviceFeeTier4.get(); }
        public double getInterestCapTier1() { return cfg.interestCapTier1.get(); }
        public double getInterestCapTier2() { return cfg.interestCapTier2.get(); }
        public double getInterestCapTier3() { return cfg.interestCapTier3.get(); }
        public double getInterestCapTier4() { return cfg.interestCapTier4.get(); }
        public double getRateDurationSlope() { return cfg.rateDurationSlope.get(); }
        public double getDurabilityReturnThreshold() { return cfg.durabilityReturnThreshold.get(); }
        public double getDurabilityDepreciationMultiplier() { return cfg.durabilityDepreciationMultiplier.get(); }
        public double getFractionalDebtXPMultiplier() { return cfg.fractionalDebtXPMultiplier.get(); }
        public int getMaxBorrowStacks() { return cfg.maxBorrowStacks.get(); }
        public int getPenaltyGraceDays() { return cfg.penaltyGraceDays.get(); }
        public double getPenaltyXPMultiplier() { return cfg.penaltyXPMultiplier.get(); }
        @SuppressWarnings("unchecked")
        public List<Double> getExtensionOptions() { return (List<Double>) cfg.extensionOptions.get(); }
        public double getExtensionXPMult() { return cfg.extensionXPMult.get(); }
        public int getExtensionMinXP() { return cfg.extensionMinXP.get(); }
        public double getDsWood() { return cfg.dsWood.get(); }
        public double getDsStone() { return cfg.dsStone.get(); }
        public double getDsIron() { return cfg.dsIron.get(); }
        public double getDsDiamond() { return cfg.dsDiamond.get(); }
        public double getDsNetherite() { return cfg.dsNetherite.get(); }
        public double getDsSmeltCost() { return cfg.dsSmeltCost.get(); }
        public double getDsSmithCost() { return cfg.dsSmithCost.get(); }
        public double getDsCutCost() { return cfg.dsCutCost.get(); }
        public double getDsCraftMult() { return cfg.dsCraftMult.get(); }
        public double getDsDefault() { return cfg.dsDefault.get(); }
        public double getDsCycle() { return cfg.dsCycle.get(); }
        public int getPenLightThresh() { return cfg.penLightThresh.get(); }
        public int getPenMediumThresh() { return cfg.penMediumThresh.get(); }
        public int getPenHeavyThresh() { return cfg.penHeavyThresh.get(); }
        public int getPenEffectDuration() { return cfg.penEffectDuration.get(); }
        public int getPenDeleteInterval() { return cfg.penDeleteInterval.get(); }
        public int getPenDevastateInterval() { return cfg.penDevastateInterval.get(); }
        public int getPenDevastateSlots() { return cfg.penDevastateSlots.get(); }
        public double getPenMaxHealth() { return cfg.penMaxHealth.get(); }
        public int getMaxBorrowDays() { return cfg.maxBorrowDays.get(); }
        public int getDefaultBorrowDays() { return cfg.defaultBorrowDays.get(); }
        public int getMinSearchChars() { return cfg.minSearchChars.get(); }
    }
}
