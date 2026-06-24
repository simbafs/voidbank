package com.voidbank.void_bank.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public class LoanRecord {
    private final ResourceLocation itemId;
    private final int count;
    private final long borrowGameTime;
    private double dailyRate;
    private final double originalDeadlineDays;
    private double extraDays;
    private final LoanPlan plan;
    private boolean extended;
    private int extensionCount;

    public enum LoanPlan {
        SHORT_TERM,
        MEDIUM_TERM,
        LONG_TERM
    }

    public LoanRecord(ResourceLocation itemId, int count, long borrowGameTime,
                      double dailyRate, double deadlineDays, LoanPlan plan) {
        this.itemId = itemId;
        this.count = count;
        this.borrowGameTime = borrowGameTime;
        this.dailyRate = dailyRate;
        this.originalDeadlineDays = deadlineDays;
        this.extraDays = 0;
        this.plan = plan;
        this.extended = false;
        this.extensionCount = 0;
    }

    public ResourceLocation getItemId() { return itemId; }
    public int getCount() { return count; }
    public long getBorrowGameTime() { return borrowGameTime; }
    public double getDailyRate() { return dailyRate; }
    public double getDeadlineDays() { return originalDeadlineDays + extraDays; }
    public LoanPlan getPlan() { return plan; }
    public boolean isExtended() { return extended; }
    public int getExtensionCount() { return extensionCount; }
    public double getExtraDays() { return extraDays; }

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
        double totalDeadline = originalDeadlineDays + extraDays;
        return totalDeadline - getDaysElapsed(currentGameTime);
    }

    public boolean isOverdue(long currentGameTime) {
        return getDaysLeft(currentGameTime) <= 0;
    }

    public int getTotalDue(long currentGameTime) {
        double days = getDaysElapsed(currentGameTime);
        double raw = count * Math.pow(1.0 + dailyRate, days);
        int due = (int) Math.round(raw);
        return Math.max(count, due);
    }

    public CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        tag.putString("item", itemId.toString());
        tag.putInt("count", count);
        tag.putLong("borrowTime", borrowGameTime);
        tag.putDouble("dailyRate", dailyRate);
        tag.putDouble("deadlineDays", originalDeadlineDays);
        tag.putDouble("extraDays", extraDays);
        tag.putString("plan", plan.name());
        tag.putBoolean("extended", extended);
        tag.putInt("extensionCount", extensionCount);
        return tag;
    }

    public static LoanRecord deserialize(CompoundTag tag) {
        ResourceLocation itemId = ResourceLocation.parse(tag.getString("item"));
        int count = tag.getInt("count");
        long borrowGameTime = tag.getLong("borrowTime");
        double dailyRate = tag.getDouble("dailyRate");
        double deadlineDays = tag.getDouble("deadlineDays");
        LoanPlan plan = LoanPlan.valueOf(tag.getString("plan"));
        LoanRecord record = new LoanRecord(itemId, count, borrowGameTime, dailyRate, deadlineDays, plan);
        if (tag.getBoolean("extended")) {
            record.extended = true;
            record.extensionCount = tag.getInt("extensionCount");
            record.extraDays = tag.getDouble("extraDays");
        }
        return record;
    }
}
