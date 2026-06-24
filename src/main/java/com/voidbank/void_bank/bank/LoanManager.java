package com.voidbank.void_bank.bank;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.data.LoanRecord;
import com.voidbank.void_bank.data.PlayerDebtData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class LoanManager {

    private static final org.slf4j.Logger LOG = VoidBank.LOGGER;

    public static LoanRecord createLoan(ResourceLocation itemId, int count, long currentGameTime,
                                         double dsScore, LoanRecord.LoanPlan plan) {
        double[] rates = InterestCalculator.getLoanRates(dsScore);
        double rate = switch (plan) {
            case SHORT_TERM -> rates[0];
            case MEDIUM_TERM -> rates[1];
            case LONG_TERM -> rates[2];
        };
        double deadlineDays = InterestCalculator.getDeadlineDays(plan);

        return new LoanRecord(itemId, count, currentGameTime, rate, deadlineDays, plan);
    }

    public static boolean repayLoan(ServerPlayer player, PlayerDebtData data, int loanIndex) {
        if (loanIndex < 0 || loanIndex >= data.getLoans().size()) {
            LOG.warn("[repay] invalid index {} (total loans: {})", loanIndex, data.getLoans().size());
            return false;
        }

        LoanRecord loan = data.getLoans().get(loanIndex);
        int totalDue = loan.getTotalDue(player.serverLevel().getGameTime());
        ResourceLocation itemId = loan.getItemId();
        int playerCount = countItemsInInventory(player, itemId);

        LOG.debug("[repay] item={} borrowed={} due={} playerHas={} rate={}%",
                itemId, loan.getCount(), totalDue, playerCount,
                String.format("%.1f", loan.getDailyRate() * 100));

        if (playerCount >= totalDue) {
            removeItemsFromInventory(player, itemId, totalDue);
            data.removeLoan(loanIndex);
            LOG.debug("[repay] SUCCESS: removed {} from player, loan cleared", totalDue);
            return true;
        }

        LOG.debug("[repay] FAILED: player has {} but needs {}", playerCount, totalDue);
        return false;
    }

    public static boolean extendLoan(ServerPlayer player, PlayerDebtData debtData, int loanIndex,
                                      double extraDays, double newRate, int xpCost) {
        if (loanIndex < 0 || loanIndex >= debtData.getLoans().size()) {
            LOG.warn("[extend] invalid index {}", loanIndex);
            return false;
        }

        LoanRecord loan = debtData.getLoans().get(loanIndex);
        int playerXP = player.totalExperience;

        LOG.debug("[extend] item={} extraDays={} newRate={} xpCost={} playerXP={}",
                loan.getItemId(), extraDays, newRate, xpCost, playerXP);

        if (playerXP >= xpCost) {
            player.giveExperiencePoints(-xpCost);
            loan.markExtended(newRate, extraDays);
            LOG.debug("[extend] SUCCESS: new rate={} new deadline={}", newRate, loan.getDeadlineDays());
            return true;
        }

        LOG.debug("[extend] FAILED: need {} XP, player has {}", xpCost, playerXP);
        return false;
    }

    public static int countItemsInInventory(ServerPlayer player, ResourceLocation itemId) {
        int count = 0;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemId);
        if (item == null) return 0;

        for (var stack : player.getInventory().items) {
            if (stack.getItem() == item) {
                count += stack.getCount();
            }
        }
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
}
