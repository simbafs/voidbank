package com.voidbank.void_bank.network;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.attachment.ModAttachments;
import com.voidbank.void_bank.bank.DifficultyScorer;
import com.voidbank.void_bank.bank.InterestCalculator;
import com.voidbank.void_bank.bank.LoanManager;
import com.voidbank.void_bank.data.LoanRecord;
import com.voidbank.void_bank.data.PlayerDebtData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RepayLoanPacket(int loanIndex, boolean payPenaltyWithXP) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RepayLoanPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VoidBank.MODID, "repay_loan"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RepayLoanPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, RepayLoanPacket::loanIndex,
                    ByteBufCodecs.BOOL, RepayLoanPacket::payPenaltyWithXP,
                    RepayLoanPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RepayLoanPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            var debtData = player.getData(ModAttachments.PLAYER_DEBT);
            if (packet.loanIndex < 0 || packet.loanIndex >= debtData.getLoans().size()) {
                PacketDistributor.sendToPlayer(player, new RepayResultPacket(false, "Invalid loan index."));
                return;
            }
            LoanRecord loan = debtData.getLoans().get(packet.loanIndex);
            ResourceLocation itemId = loan.getItemId();
            int totalDue = loan.getTotalDue(player.serverLevel().getGameTime());
            int penalty = loan.getPenaltyItems(player.serverLevel().getGameTime());
            int playerCount = LoanManager.countItemsInInventory(player, itemId);
            var item = BuiltInRegistries.ITEM.get(itemId);
            String itemName = item != null ? item.getDescription().getString() : itemId.toString();

            boolean ok = LoanManager.repayLoan(player, debtData, packet.loanIndex, packet.payPenaltyWithXP);

            if (ok) {
                int historyCount = loan.usesDurabilityRepayment() ? loan.getCount() : totalDue;
                debtData.addHistory(new PlayerDebtData.HistoryEntry(
                        player.serverLevel().getGameTime(), PlayerDebtData.HistoryAction.REPAY,
                        itemId, historyCount, loan.getDailyRate(), (int)loan.getOriginalDeadlineDays(),
                        penalty, packet.payPenaltyWithXP));
                String msg = loan.usesDurabilityRepayment()
                        ? "Repaid " + loan.getCount() + " qualified " + itemName
                        : "Repaid " + totalDue + " " + itemName;
                if (penalty > 0) msg += " + " + penalty + " penalty " + (packet.payPenaltyWithXP ? "via XP" : "items");
                PacketDistributor.sendToPlayer(player, new RepayResultPacket(true, msg));
            } else {
                String detail;
                if (loan.usesDurabilityRepayment()) {
                    // Previous failure messages assumed every loan repaid with item counts. New durable loans
                    // repay principal as qualified gear and all fractional fee/depreciation as XP.
                    int eligible = LoanManager.countEligibleDurableItems(player, loan);
                    int xpNeeded = LoanManager.getDurableRepayXP(player, loan,
                            player.serverLevel().getGameTime(), packet.payPenaltyWithXP);
                    int itemNeeded = loan.getCount() + (packet.payPenaltyWithXP ? 0 : penalty);
                    detail = String.format("Need %d qualified %s + %d XP, have %d qualified + %d XP",
                            itemNeeded, itemName, xpNeeded, eligible, player.totalExperience);
                } else if (packet.payPenaltyWithXP && penalty > 0) {
                    double dsScore = DifficultyScorer.calculateDS(player.serverLevel(),
                            new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(itemId)));
                    int xpNeeded = InterestCalculator.getPenaltyXP(dsScore, penalty);
                    detail = String.format("Need %d %s + %d XP, have %d items + %d XP",
                            totalDue, itemName, xpNeeded, playerCount, player.totalExperience);
                } else {
                    int need = totalDue + (penalty > 0 ? penalty : 0);
                    detail = String.format("Need %d %s (x%d @ %.0f%%/d + %d penalty), have %d",
                            need, itemName, loan.getCount(), loan.getDailyRate() * 100, penalty, playerCount);
                }
                PacketDistributor.sendToPlayer(player, new RepayResultPacket(false, detail));
            }
            SyncPlayerDebtPacket.syncToPlayer(player);
        });
    }
}
