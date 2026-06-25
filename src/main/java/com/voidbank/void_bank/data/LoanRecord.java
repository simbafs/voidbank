package com.voidbank.void_bank.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import com.voidbank.void_bank.bank.InterestCalculator;
import com.voidbank.void_bank.VoidBankPlatform;

public class LoanRecord {
    private final ResourceLocation itemId;
    private final int count;
    private final long borrowGameTime;
    private double dailyRate;
    private final double originalDeadlineDays;
    private final double penaltyBase;
    private final int tier;
    private double extraDays;
    private boolean extended;
    private int extensionCount;
    private int borrowDamage;
    private int borrowMaxDamage;

    public LoanRecord(ResourceLocation itemId, int count, long borrowGameTime,
                      double dailyRate, double deadlineDays, double penaltyBase, int tier) {
        this.itemId = itemId;
        this.count = count;
        this.borrowGameTime = borrowGameTime;
        this.dailyRate = dailyRate;
        this.originalDeadlineDays = deadlineDays;
        this.penaltyBase = penaltyBase;
        this.tier = tier;
        this.extraDays = 0;
        this.extended = false;
        this.extensionCount = 0;
        this.borrowDamage = 0;
        this.borrowMaxDamage = 0;
    }

    public ResourceLocation getItemId() { return itemId; }
    public int getCount() { return count; }
    public long getBorrowGameTime() { return borrowGameTime; }
    public double getDailyRate() { return dailyRate; }
    public double getDeadlineDays() { return originalDeadlineDays + extraDays; }
    public double getOriginalDeadlineDays() { return originalDeadlineDays; }
    public double getPenaltyBase() { return penaltyBase; }
    public int getTier() { return tier; }
    public boolean isExtended() { return extended; }
    public int getExtensionCount() { return extensionCount; }
    public double getExtraDays() { return extraDays; }
    public int getBorrowDamage() { return borrowDamage; }
    public int getBorrowMaxDamage() { return borrowMaxDamage; }

    public void setBorrowDurability(int damage, int maxDamage) {
        this.borrowDamage = Math.max(0, damage);
        this.borrowMaxDamage = Math.max(0, maxDamage);
    }

    public void markExtended(double newRate, double addedDays) {
        this.extended = true;
        this.extensionCount++;
        this.dailyRate = newRate;
        this.extraDays += addedDays;
    }

    public double getDaysElapsed(long currentGameTime) {
        return (currentGameTime - borrowGameTime) / 24000.0;
    }

    public double getDaysLeft(long currentGameTime) {
        return originalDeadlineDays + extraDays - getDaysElapsed(currentGameTime);
    }

    public boolean isOverdue(long currentGameTime) {
        return getDaysLeft(currentGameTime) <= 0;
    }

    /** Penalty items: 0 if ≤ graceDays left, else ceil(count × penaltyBase × remaining/total) */
    public int getPenaltyItems(long currentGameTime) {
        double remaining = getDaysLeft(currentGameTime);
        double total = originalDeadlineDays + extraDays;
        if (remaining <= VoidBankPlatform.getConfig().getPenaltyGraceDays() || total <= 0) return 0;
        return (int) Math.ceil(count * penaltyBase * remaining / total);
    }

    public int getTotalDue(long currentGameTime) {
        // Previous behavior used daily compound interest, so even modest daily rates made long loans
        // impossible to repay. New behavior is fee + linear rent, rounded up for stackable item repayment.
        double raw = count * (1.0 + getExtraCostRatio(currentGameTime));
        return Math.max(count, (int) Math.ceil(raw));
    }

    public double getExtraCostRatio(long currentGameTime) {
        // Uses DS-based tier index so service fee, rate, and cost cap all scale with item rarity.
        return InterestCalculator.calculateExtraCostRatio(tier, dailyRate, getDaysElapsed(currentGameTime));
    }

    public boolean usesDurabilityRepayment() {
        var item = BuiltInRegistries.ITEM.get(itemId);
        return item != null && item.getDefaultInstance().isDamageableItem();
    }

    public CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        tag.putString("item", itemId.toString());
        tag.putInt("count", count);
        tag.putLong("borrowTime", borrowGameTime);
        tag.putDouble("dailyRate", dailyRate);
        tag.putDouble("deadlineDays", originalDeadlineDays);
        tag.putDouble("extraDays", extraDays);
        tag.putDouble("penaltyBase", penaltyBase);
        tag.putInt("tier", tier);
        tag.putBoolean("extended", extended);
        tag.putInt("extensionCount", extensionCount);
        tag.putInt("borrowDamage", borrowDamage);
        tag.putInt("borrowMaxDamage", borrowMaxDamage);
        return tag;
    }

    public static LoanRecord deserialize(CompoundTag tag) {
        ResourceLocation itemId = ResourceLocation.parse(tag.getString("item"));
        int count = tag.getInt("count");
        long borrowGameTime = tag.getLong("borrowTime");
        double dailyRate = tag.getDouble("dailyRate");
        double deadlineDays = tag.getDouble("deadlineDays");
        double penaltyBase = tag.contains("penaltyBase") ? tag.getDouble("penaltyBase") : 0.02;
        // Infer tier from stored penaltyBase for legacy NBT; new saves include the tier field.
        int tier = tag.contains("tier") ? tag.getInt("tier") : inferTierFromPenaltyBase(penaltyBase);
        LoanRecord record = new LoanRecord(itemId, count, borrowGameTime, dailyRate, deadlineDays, penaltyBase, tier);
        record.borrowDamage = tag.getInt("borrowDamage");
        // Previous saves did not store durability snapshots. New saves do; legacy durable loans are treated
        // as if the bank lent a full-durability item, matching the item stacks the bank creates on borrow.
        record.borrowMaxDamage = tag.contains("borrowMaxDamage") ? tag.getInt("borrowMaxDamage") : 0;
        if (tag.getBoolean("extended")) {
            record.extended = true;
            record.extensionCount = tag.getInt("extensionCount");
            record.extraDays = tag.getDouble("extraDays");
        }
        return record;
    }

    /**
     * Maps a stored penaltyBase value to a DS tier index for legacy saves.
     * Compares penaltyBase against configured tier rate boundaries.
     */
    private static int inferTierFromPenaltyBase(double penaltyBase) {
        var cfg = VoidBankPlatform.getConfig();
        double mid13 = (cfg.getBaseRateTier1() + cfg.getBaseRateTier2()) / 2.0;
        double mid24 = (cfg.getBaseRateTier2() + cfg.getBaseRateTier3()) / 2.0;
        double mid34 = (cfg.getBaseRateTier3() + cfg.getBaseRateTier4()) / 2.0;
        if (penaltyBase < mid13) return 0;
        if (penaltyBase < mid24) return 1;
        if (penaltyBase < mid34) return 2;
        return 3;
    }
}
