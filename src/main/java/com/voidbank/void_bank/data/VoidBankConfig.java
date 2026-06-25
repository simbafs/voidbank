package com.voidbank.void_bank.data;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.Arrays;
import java.util.List;

public class VoidBankConfig {
    public static final ModConfigSpec SPEC;
    public static final VoidBankConfig INSTANCE;

    // ── Economy ──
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

    // ── Extension ──
    public final ModConfigSpec.ConfigValue<List<? extends Double>> extensionOptions;
    public final ModConfigSpec.DoubleValue extensionXPMult;
    public final ModConfigSpec.IntValue extensionMinXP;

    // ── Difficulty ──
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

    // ── Penalties ──
    public final ModConfigSpec.IntValue penLightThresh;
    public final ModConfigSpec.IntValue penMediumThresh;
    public final ModConfigSpec.IntValue penHeavyThresh;
    public final ModConfigSpec.IntValue penEffectDuration;
    public final ModConfigSpec.IntValue penDeleteInterval;
    public final ModConfigSpec.IntValue penDevastateInterval;
    public final ModConfigSpec.IntValue penDevastateSlots;
    public final ModConfigSpec.DoubleValue penMaxHealth;

    // ── Limits ──
    public final ModConfigSpec.IntValue maxBorrowDays;
    public final ModConfigSpec.IntValue defaultBorrowDays;
    public final ModConfigSpec.IntValue minSearchChars;

    static {
        Pair<VoidBankConfig, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(VoidBankConfig::new);
        INSTANCE = pair.getLeft();
        SPEC = pair.getRight();
    }

    private VoidBankConfig(ModConfigSpec.Builder b) {
        b.push("Economy");
        baseRateThreshold2 = b.comment("DS score ≤ this → use tier 1 base rate").translation("void_bank.config.base_rate_threshold_2")
                .defineInRange("baseRateThreshold2", 10, 1, 10000);
        baseRateTier1 = b.comment("Daily linear rate when DS ≤ threshold 2 (e.g. 0.003 = 0.3%/day)").translation("void_bank.config.base_rate_tier_1")
                .defineInRange("baseRateTier1", 0.003, 0.0, 1.0);
        baseRateThreshold3 = b.comment("DS score ≤ this → use tier 2 base rate").translation("void_bank.config.base_rate_threshold_3")
                .defineInRange("baseRateThreshold3", 50, 1, 10000);
        baseRateTier2 = b.comment("Daily linear rate between threshold 2 and 3").translation("void_bank.config.base_rate_tier_2")
                .defineInRange("baseRateTier2", 0.0045, 0.0, 1.0);
        baseRateThreshold4 = b.comment("DS score ≤ this → use tier 3 base rate").translation("void_bank.config.base_rate_threshold_4")
                .defineInRange("baseRateThreshold4", 200, 1, 10000);
        baseRateTier3 = b.comment("Daily linear rate between threshold 3 and 4").translation("void_bank.config.base_rate_tier_3")
                .defineInRange("baseRateTier3", 0.007, 0.0, 1.0);
        baseRateTier4 = b.comment("Daily linear rate when DS > threshold 4 (rarest items)").translation("void_bank.config.base_rate_tier_4")
                .defineInRange("baseRateTier4", 0.01, 0.0, 1.0);
        rateDurationSlope = b.comment("Duration multiplier: rate = baseRate * (1 + this * (days-1)/(maxDays-1)). 0 = flat rate, 0.5 = 1.5x at max days").translation("void_bank.config.rate_duration_slope")
                .defineInRange("rateDurationSlope", 0.5, 0.0, 5.0);
        serviceFeeTier1 = b.comment("Flat fee for tier 1 loans; prevents short-term free borrowing").translation("void_bank.config.service_fee_tier_1")
                .defineInRange("serviceFeeTier1", 0.06, 0.0, 10.0);
        serviceFeeTier2 = b.comment("Flat fee for tier 2 loans").translation("void_bank.config.service_fee_tier_2")
                .defineInRange("serviceFeeTier2", 0.08, 0.0, 10.0);
        serviceFeeTier3 = b.comment("Flat fee for tier 3 loans").translation("void_bank.config.service_fee_tier_3")
                .defineInRange("serviceFeeTier3", 0.10, 0.0, 10.0);
        serviceFeeTier4 = b.comment("Flat fee for tier 4 loans").translation("void_bank.config.service_fee_tier_4")
                .defineInRange("serviceFeeTier4", 0.15, 0.0, 10.0);
        interestCapTier1 = b.comment("Maximum extra cost ratio for tier 1 loans").translation("void_bank.config.interest_cap_tier_1")
                .defineInRange("interestCapTier1", 0.50, 0.0, 10.0);
        interestCapTier2 = b.comment("Maximum extra cost ratio for tier 2 loans").translation("void_bank.config.interest_cap_tier_2")
                .defineInRange("interestCapTier2", 0.75, 0.0, 10.0);
        interestCapTier3 = b.comment("Maximum extra cost ratio for tier 3 loans").translation("void_bank.config.interest_cap_tier_3")
                .defineInRange("interestCapTier3", 1.00, 0.0, 10.0);
        interestCapTier4 = b.comment("Maximum extra cost ratio for tier 4 loans").translation("void_bank.config.interest_cap_tier_4")
                .defineInRange("interestCapTier4", 1.50, 0.0, 10.0);
        durabilityReturnThreshold = b.comment("Durable items must be returned with at least this remaining durability ratio").translation("void_bank.config.durability_return_threshold")
                .defineInRange("durabilityReturnThreshold", 0.90, 0.0, 1.0);
        durabilityDepreciationMultiplier = b.comment("Extra XP cost multiplier for durability lost while borrowed").translation("void_bank.config.durability_depreciation_multiplier")
                .defineInRange("durabilityDepreciationMultiplier", 1.5, 0.0, 10.0);
        fractionalDebtXPMultiplier = b.comment("XP cost = ceil(fractional item value × DS × this)").translation("void_bank.config.fractional_debt_xp_multiplier")
                .defineInRange("fractionalDebtXPMultiplier", 1.0, 0.0, 100.0);
        maxBorrowStacks = b.comment("Max borrow amounts = item max stack size × this").translation("void_bank.config.max_borrow_stacks")
                .defineInRange("maxBorrowStacks", 9, 1, 54);
        penaltyGraceDays = b.comment("Days before deadline with 0 penalty").translation("void_bank.config.penalty_grace_days")
                .defineInRange("penaltyGraceDays", 3, 0, 99);
        penaltyXPMultiplier = b.comment("XP cost = ceil(DS × penaltyItems × this)").translation("void_bank.config.penalty_xp_multiplier")
                .defineInRange("penaltyXPMultiplier", 0.5, 0.0, 100.0);
        b.pop();

        b.push("Extension");
        extensionOptions = b.comment("List of [extraDays, rateMultiplier, xpBase] triplets for extension options")
                .translation("void_bank.config.extension_options")
                .defineList("extensionOptions", Arrays.asList(3.0, 1.1, 5.0, 7.0, 1.2, 12.0, 14.0, 1.35, 25.0),
                        e -> e instanceof Double);
        extensionXPMult = b.comment("Extension XP cost: ceil(DS × this × xpBase)").translation("void_bank.config.extension_xp_mult")
                .defineInRange("extensionXPMult", 0.05, 0.0, 1.0);
        extensionMinXP = b.comment("Minimum XP cost for extension").translation("void_bank.config.extension_min_xp")
                .defineInRange("extensionMinXP", 1, 1, 10000);
        b.pop();

        b.push("Difficulty");
        dsWood = b.comment("DS for blocks needing wood pickaxe+").translation("void_bank.config.ds_wood")
                .defineInRange("dsWood", 1.0, 0.0, 1000.0);
        dsStone = b.comment("DS for blocks needing stone pickaxe+").translation("void_bank.config.ds_stone")
                .defineInRange("dsStone", 5.0, 0.0, 1000.0);
        dsIron = b.comment("DS for blocks needing iron pickaxe+").translation("void_bank.config.ds_iron")
                .defineInRange("dsIron", 15.0, 0.0, 1000.0);
        dsDiamond = b.comment("DS for blocks needing diamond pickaxe+").translation("void_bank.config.ds_diamond")
                .defineInRange("dsDiamond", 50.0, 0.0, 1000.0);
        dsNetherite = b.comment("DS for blocks needing netherite pickaxe+").translation("void_bank.config.ds_netherite")
                .defineInRange("dsNetherite", 200.0, 0.0, 1000.0);
        dsSmeltCost = b.comment("DS processing cost for smelting/blasting").translation("void_bank.config.ds_smelting")
                .defineInRange("dsSmeltCost", 10.0, 0.0, 1000.0);
        dsSmithCost = b.comment("DS processing cost for smithing table").translation("void_bank.config.ds_smithing")
                .defineInRange("dsSmithCost", 50.0, 0.0, 1000.0);
        dsCutCost = b.comment("DS processing cost for stonecutter").translation("void_bank.config.ds_stonecutter")
                .defineInRange("dsCutCost", 5.0, 0.0, 1000.0);
        dsCraftMult = b.comment("DS craft cost = (ingredientCount - 1) × this").translation("void_bank.config.ds_craft_mult")
                .defineInRange("dsCraftMult", 2.0, 0.0, 100.0);
        dsDefault = b.comment("Default DS processing cost for unknown recipe types").translation("void_bank.config.ds_default")
                .defineInRange("dsDefault", 20.0, 0.0, 1000.0);
        dsCycle = b.comment("DS penalty score when a recipe cycle is detected").translation("void_bank.config.ds_cycle")
                .defineInRange("dsCycle", 50.0, 0.0, 1000.0);
        b.pop();

        b.push("Penalties");
        penLightThresh = b.comment("Total DS debt below this → light penalty (Void Mark)").translation("void_bank.config.pen_light_threshold")
                .defineInRange("penLightThresh", 100, 1, 100000);
        penMediumThresh = b.comment("Total DS debt below this → medium penalty (Void Weight)").translation("void_bank.config.pen_medium_threshold")
                .defineInRange("penMediumThresh", 500, 1, 100000);
        penHeavyThresh = b.comment("Total DS debt above this → heavy penalty (Void Hunt)").translation("void_bank.config.pen_heavy_threshold")
                .defineInRange("penHeavyThresh", 2000, 1, 100000);
        penEffectDuration = b.comment("Penalty effect application duration in ticks (20 = 1s)").translation("void_bank.config.pen_effect_duration")
                .defineInRange("penEffectDuration", 200, 20, 72000);
        penDeleteInterval = b.comment("Medium penalty: random slot delete interval in ticks (24000 = 1 game day)").translation("void_bank.config.pen_delete_interval")
                .defineInRange("penDeleteInterval", 24000, 100, 720000);
        penDevastateInterval = b.comment("Heavy penalty: mass slot destroy interval in ticks (168000 = 7 days)").translation("void_bank.config.pen_devastate_interval")
                .defineInRange("penDevastateInterval", 168000, 100, 720000);
        penDevastateSlots = b.comment("Heavy penalty: slots destroyed per mass event").translation("void_bank.config.pen_devastate_slots")
                .defineInRange("penDevastateSlots", 5, 1, 36);
        penMaxHealth = b.comment("Heavy penalty: max health forced to this value").translation("void_bank.config.pen_max_health")
                .defineInRange("penMaxHealth", 10.0, 1.0, 20.0);
        b.pop();

        b.push("Limits");
        maxBorrowDays = b.comment("Max borrow days (slider upper bound)").translation("void_bank.config.max_borrow_days")
                .defineInRange("maxBorrowDays", 99, 1, 365);
        defaultBorrowDays = b.comment("Default borrow days (slider initial position)").translation("void_bank.config.default_borrow_days")
                .defineInRange("defaultBorrowDays", 7, 1, 99);
        minSearchChars = b.comment("Minimum characters typed before search activates").translation("void_bank.config.min_search_chars")
                .defineInRange("minSearchChars", 2, 1, 5);
        b.pop();
    }
}
