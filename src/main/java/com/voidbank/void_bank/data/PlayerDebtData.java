package com.voidbank.void_bank.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PlayerDebtData implements INBTSerializable<CompoundTag> {
    private final List<LoanRecord> loans = new ArrayList<>();
    private final List<ResourceLocation> borrowHistory = new ArrayList<>();
    private final List<HistoryEntry> history = new ArrayList<>();
    private boolean penaltyApplied;
    private int penaltyLevel;

    public enum HistoryAction { BORROW, REPAY, EXTEND }

    public record HistoryEntry(long gameTime, HistoryAction action, ResourceLocation itemId,
                                int count, double rate, int days, int penaltyItems, boolean penaltyWithXP) {
        public CompoundTag serialize() {
            CompoundTag t = new CompoundTag();
            t.putLong("time", gameTime);
            t.putString("action", action.name());
            t.putString("item", itemId.toString());
            t.putInt("count", count);
            t.putDouble("rate", rate);
            t.putInt("days", days);
            t.putInt("penalty", penaltyItems);
            t.putBoolean("penaltyXP", penaltyWithXP);
            return t;
        }
        public static HistoryEntry deserialize(CompoundTag t) {
            return new HistoryEntry(t.getLong("time"), HistoryAction.valueOf(t.getString("action")),
                    ResourceLocation.parse(t.getString("item")), t.getInt("count"),
                    t.getDouble("rate"), t.getInt("days"), t.getInt("penalty"), t.getBoolean("penaltyXP"));
        }
    }

    public List<LoanRecord> getLoans() { return Collections.unmodifiableList(loans); }
    public void addLoan(LoanRecord r) { loans.add(r); }
    public void removeLoan(int i) { if (i>=0 && i<loans.size()) loans.remove(i); }
    public void replaceAllLoans(List<LoanRecord> nl) { loans.clear(); loans.addAll(nl); }

    public List<ResourceLocation> getBorrowHistory() { return Collections.unmodifiableList(borrowHistory); }
    public void addBorrowHistory(ResourceLocation id) { borrowHistory.remove(id); borrowHistory.addFirst(id); }
    public void replaceBorrowHistory(List<ResourceLocation> h) { borrowHistory.clear(); borrowHistory.addAll(h); }

    public List<HistoryEntry> getHistory() { return Collections.unmodifiableList(history); }
    public void addHistory(HistoryEntry e) { history.addFirst(e); }
    public void replaceHistory(List<HistoryEntry> h) { history.clear(); history.addAll(h); }

    public boolean hasPenalty() { return penaltyApplied; }
    public void setPenalty(boolean a) { penaltyApplied = a; }
    public int getPenaltyLevel() { return penaltyLevel; }
    public void setPenaltyLevel(int l) { penaltyLevel = l; }
    public int getTotalDebtDS() { int t=0; for (LoanRecord l:loans) t+=l.getCount(); return t; }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider p) {
        CompoundTag tag = new CompoundTag();
        ListTag ll = new ListTag(); for (LoanRecord l : loans) ll.add(l.serialize()); tag.put("loans", ll);
        ListTag hl = new ListTag(); for (ResourceLocation id : borrowHistory) hl.add(StringTag.valueOf(id.toString())); tag.put("borrowHistory", hl);
        ListTag hh = new ListTag(); for (HistoryEntry e : history) hh.add(e.serialize()); tag.put("history", hh);
        tag.putBoolean("penaltyApplied", penaltyApplied);
        tag.putInt("penaltyLevel", penaltyLevel);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider p, CompoundTag tag) {
        loans.clear(); ListTag ll = tag.getList("loans", Tag.TAG_COMPOUND);
        for (int i=0; i<ll.size(); i++) loans.add(LoanRecord.deserialize(ll.getCompound(i)));
        borrowHistory.clear(); ListTag hl = tag.getList("borrowHistory", Tag.TAG_STRING);
        for (int i=0; i<hl.size(); i++) borrowHistory.add(ResourceLocation.parse(hl.getString(i)));
        history.clear(); ListTag hh = tag.getList("history", Tag.TAG_COMPOUND);
        for (int i=0; i<hh.size(); i++) history.add(HistoryEntry.deserialize(hh.getCompound(i)));
        penaltyApplied = tag.getBoolean("penaltyApplied");
        penaltyLevel = tag.getInt("penaltyLevel");
    }
}
