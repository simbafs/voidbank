package com.voidbank.void_bank.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PlayerDebtData implements INBTSerializable<CompoundTag> {
    private final List<LoanRecord> loans = new ArrayList<>();
    private boolean penaltyApplied;
    private int penaltyLevel;

    public List<LoanRecord> getLoans() {
        return Collections.unmodifiableList(loans);
    }

    public void addLoan(LoanRecord record) {
        loans.add(record);
    }

    public void removeLoan(int index) {
        if (index >= 0 && index < loans.size()) {
            loans.remove(index);
        }
    }

    public void replaceAllLoans(List<LoanRecord> newLoans) {
        loans.clear();
        loans.addAll(newLoans);
    }

    public boolean hasPenalty() { return penaltyApplied; }
    public void setPenalty(boolean applied) { this.penaltyApplied = applied; }
    public int getPenaltyLevel() { return penaltyLevel; }
    public void setPenaltyLevel(int level) { this.penaltyLevel = level; }

    public int getTotalDebtDS() {
        int total = 0;
        for (LoanRecord loan : loans) {
            total += loan.getCount();
        }
        return total;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        ListTag loanList = new ListTag();
        for (LoanRecord loan : loans) {
            loanList.add(loan.serialize());
        }
        tag.put("loans", loanList);
        tag.putBoolean("penaltyApplied", penaltyApplied);
        tag.putInt("penaltyLevel", penaltyLevel);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        loans.clear();
        ListTag loanList = tag.getList("loans", Tag.TAG_COMPOUND);
        for (int i = 0; i < loanList.size(); i++) {
            loans.add(LoanRecord.deserialize(loanList.getCompound(i)));
        }
        penaltyApplied = tag.getBoolean("penaltyApplied");
        penaltyLevel = tag.getInt("penaltyLevel");
    }
}
