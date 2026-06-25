package com.voidbank.void_bank.bank;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.data.LoanRecord;
import com.voidbank.void_bank.data.PlayerDebtData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class LoanManager {

    private static final org.slf4j.Logger LOG = VoidBank.LOGGER;

    public static LoanRecord createLoan(ResourceLocation itemId, int count, long currentGameTime,
                                          double dsScore, int borrowDays) {
        int tier = InterestCalculator.getTierIndex(dsScore);
        double baseRate = InterestCalculator.getBaseRate(dsScore);
        double rate = InterestCalculator.calculateRate(baseRate, borrowDays);
        LoanRecord loan = new LoanRecord(itemId, count, currentGameTime, rate, borrowDays, baseRate, tier);
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemId);
        ItemStack borrowed = new ItemStack(item);
        if (borrowed.isDamageableItem()) loan.setBorrowDurability(borrowed.getDamageValue(), borrowed.getMaxDamage());
        return loan;
    }

    public static boolean repayLoan(ServerPlayer player, PlayerDebtData data, int loanIndex, boolean payPenaltyWithXP) {
        if (loanIndex < 0 || loanIndex >= data.getLoans().size()) return false;
        LoanRecord loan = data.getLoans().get(loanIndex);
        long gameTime = player.serverLevel().getGameTime();
        int totalDue = loan.getTotalDue(gameTime);
        int penalty = loan.getPenaltyItems(gameTime);
        ResourceLocation itemId = loan.getItemId();
        int playerCount = countItemsInInventory(player, itemId);
        if (loan.usesDurabilityRepayment()) return repayDurableLoan(player, data, loanIndex, loan, gameTime, payPenaltyWithXP);

        LOG.debug("[repay] item={} borrowed={} due={} penalty={} playerHas={} rate={}% payXp={}",
                itemId, loan.getCount(), totalDue, penalty, playerCount,
                String.format("%.1f", loan.getDailyRate() * 100), payPenaltyWithXP);

        if (payPenaltyWithXP && penalty > 0) {
            double dsScore = DifficultyScorer.calculateDS(player.serverLevel(),
                    new net.minecraft.world.item.ItemStack(
                            net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemId)));
            int xpNeeded = InterestCalculator.getPenaltyXP(dsScore, penalty);
            if (playerCount >= totalDue && player.totalExperience >= xpNeeded) {
                removeItemsFromInventory(player, itemId, totalDue);
                player.giveExperiencePoints(-xpNeeded);
                data.removeLoan(loanIndex);
                LOG.debug("[repay] SUCCESS: removed {} items + {} XP penalty", totalDue, xpNeeded);
                return true;
            }
            LOG.debug("[repay] FAILED XP: need {} XP + {} items, have {} XP + {} items",
                    xpNeeded, totalDue, player.totalExperience, playerCount);
        } else {
            int need = totalDue + (penalty > 0 ? penalty : 0);
            if (playerCount >= need) {
                removeItemsFromInventory(player, itemId, need);
                data.removeLoan(loanIndex);
                LOG.debug("[repay] SUCCESS: removed {} items ({} due + {} penalty)", need, totalDue, penalty);
                return true;
            }
            LOG.debug("[repay] FAILED: need {} items, have {}", need, playerCount);
        }
        return false;
    }

    public static boolean extendLoan(ServerPlayer player, PlayerDebtData debtData, int loanIndex,
                                      double extraDays, double newRate, int xpCost) {
        if (loanIndex < 0 || loanIndex >= debtData.getLoans().size()) return false;
        LoanRecord loan = debtData.getLoans().get(loanIndex);
        int playerXP = player.totalExperience;
        if (playerXP >= xpCost) {
            player.giveExperiencePoints(-xpCost);
            loan.markExtended(newRate, extraDays);
            return true;
        }
        return false;
    }

    public static int countItemsInInventory(ServerPlayer player, ResourceLocation itemId) {
        int count = 0;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemId);
        if (item == null) return 0;
        for (var stack : player.getInventory().items)
            if (stack.getItem() == item) count += stack.getCount();
        return count;
    }

    private static void removeItemsFromInventory(ServerPlayer player, ResourceLocation itemId, int amount) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemId);
        if (item == null) return;
        int remaining = amount;
        for (var stack : player.getInventory().items) {
            if (stack.getItem() == item) {
                int toRemove = Math.min(remaining, stack.getCount());
                stack.shrink(toRemove);
                remaining -= toRemove;
                if (remaining <= 0) break;
            }
        }
    }

    private static boolean repayDurableLoan(ServerPlayer player, PlayerDebtData data, int loanIndex, LoanRecord loan,
                                            long gameTime, boolean payPenaltyWithXP) {
        ResourceLocation itemId = loan.getItemId();
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemId);
        if (item == null) return false;

        List<ItemStack> eligibleStacks = getEligibleDurableStacks(player, itemId, loan);
        double dsScore = DifficultyScorer.calculateDS(player.serverLevel(), new ItemStack(item));
        int interestXP = InterestCalculator.getFractionalDebtXP(dsScore, loan.getCount() * loan.getExtraCostRatio(gameTime));
        int depreciationXP = InterestCalculator.getFractionalDebtXP(dsScore,
                getDurabilityDepreciationValue(eligibleStacks, loan));
        int penalty = loan.getPenaltyItems(gameTime);
        int penaltyXP = payPenaltyWithXP && penalty > 0 ? InterestCalculator.getPenaltyXP(dsScore, penalty) : 0;
        int penaltyItems = payPenaltyWithXP ? 0 : penalty;
        int xpNeeded = interestXP + depreciationXP + penaltyXP;
        int itemNeeded = loan.getCount() + penaltyItems;

        LOG.debug("[repay] durable item={} principal={} eligible={} interestXP={} depreciationXP={} penaltyItems={} penaltyXP={} playerXP={}",
                itemId, loan.getCount(), eligibleStacks.size(), interestXP, depreciationXP, penaltyItems,
                penaltyXP, player.totalExperience);

        if (eligibleStacks.size() >= itemNeeded && player.totalExperience >= xpNeeded) {
            removeDurableStacks(eligibleStacks, itemNeeded);
            if (xpNeeded > 0) player.giveExperiencePoints(-xpNeeded);
            data.removeLoan(loanIndex);
            return true;
        }
        return false;
    }

    public static int getDurableRepayXP(ServerPlayer player, LoanRecord loan, long gameTime, boolean payPenaltyWithXP) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(loan.getItemId());
        if (item == null) return 0;
        double dsScore = DifficultyScorer.calculateDS(player.serverLevel(), new ItemStack(item));
        int interestXP = InterestCalculator.getFractionalDebtXP(dsScore, loan.getCount() * loan.getExtraCostRatio(gameTime));
        int depreciationXP = InterestCalculator.getFractionalDebtXP(dsScore,
                getDurabilityDepreciationValue(getEligibleDurableStacks(player, loan.getItemId(), loan), loan));
        int penaltyXP = payPenaltyWithXP && loan.getPenaltyItems(gameTime) > 0
                ? InterestCalculator.getPenaltyXP(dsScore, loan.getPenaltyItems(gameTime)) : 0;
        return interestXP + depreciationXP + penaltyXP;
    }

    public static int countEligibleDurableItems(ServerPlayer player, LoanRecord loan) {
        return getEligibleDurableStacks(player, loan.getItemId(), loan).size();
    }

    private static List<ItemStack> getEligibleDurableStacks(ServerPlayer player, ResourceLocation itemId, LoanRecord loan) {
        List<ItemStack> stacks = new ArrayList<>();
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemId);
        if (item == null) return stacks;
        int maxDamage = Math.max(1, loan.getBorrowMaxDamage() > 0 ? loan.getBorrowMaxDamage() : new ItemStack(item).getMaxDamage());
        int borrowedRemaining = maxDamage - loan.getBorrowDamage();
        double threshold = com.voidbank.void_bank.data.VoidBankConfig.INSTANCE.durabilityReturnThreshold.get();
        int minRemaining = (int) Math.ceil(borrowedRemaining * threshold);
        for (var stack : player.getInventory().items) {
            if (stack.getItem() == item && stack.isDamageableItem() && maxDamage - stack.getDamageValue() >= minRemaining) {
                stacks.add(stack);
            }
        }
        stacks.sort(Comparator.comparingInt(ItemStack::getDamageValue));
        return stacks;
    }

    private static double getDurabilityDepreciationValue(List<ItemStack> eligibleStacks, LoanRecord loan) {
        int checked = Math.min(loan.getCount(), eligibleStacks.size());
        if (checked <= 0) return 0;
        int maxDamage = Math.max(1, loan.getBorrowMaxDamage() > 0
                ? loan.getBorrowMaxDamage() : eligibleStacks.getFirst().getMaxDamage());
        double value = 0;
        for (int i = 0; i < checked; i++) {
            int damageUsed = Math.max(0, eligibleStacks.get(i).getDamageValue() - loan.getBorrowDamage());
            value += damageUsed / (double) maxDamage;
        }
        return value * com.voidbank.void_bank.data.VoidBankConfig.INSTANCE.durabilityDepreciationMultiplier.get();
    }

    private static void removeDurableStacks(List<ItemStack> stacks, int amount) {
        for (int i = 0; i < amount && i < stacks.size(); i++) stacks.get(i).shrink(1);
    }
}
