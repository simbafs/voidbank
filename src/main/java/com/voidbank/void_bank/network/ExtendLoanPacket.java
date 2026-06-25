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
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ExtendLoanPacket(int loanIndex, int optionIndex) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ExtendLoanPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VoidBank.MODID, "extend_loan"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ExtendLoanPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, ExtendLoanPacket::loanIndex,
                    ByteBufCodecs.VAR_INT, ExtendLoanPacket::optionIndex,
                    ExtendLoanPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(ExtendLoanPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            var debtData = player.getData(ModAttachments.PLAYER_DEBT);
            if (packet.loanIndex < 0 || packet.loanIndex >= debtData.getLoans().size()) {
                PacketDistributor.sendToPlayer(player, new ExtendResultPacket(false, "Invalid loan index."));
                return;
            }
            LoanRecord loan = debtData.getLoans().get(packet.loanIndex);
            double[][] options = InterestCalculator.getExtensionOptions();
            if (packet.optionIndex < 0 || packet.optionIndex >= options.length) {
                PacketDistributor.sendToPlayer(player, new ExtendResultPacket(false, "Invalid option."));
                return;
            }
            double[] opt = options[packet.optionIndex];
            double extraDays = opt[0];
            double multiplier = opt[1];
            double xpBase = opt[2];
            double newRate = loan.getDailyRate() * multiplier;

            double dsScore = DifficultyScorer.calculateDS(player.serverLevel(),
                    new ItemStack(BuiltInRegistries.ITEM.get(loan.getItemId())));
            int xpCost = InterestCalculator.getExtensionXPCost(dsScore, xpBase);
            var item = BuiltInRegistries.ITEM.get(loan.getItemId());
            String itemName = item != null ? item.getDescription().getString() : loan.getItemId().toString();

            boolean ok = LoanManager.extendLoan(player, debtData, packet.loanIndex, extraDays, newRate, xpCost);
            if (ok) {
                debtData.addHistory(new PlayerDebtData.HistoryEntry(
                        player.serverLevel().getGameTime(), PlayerDebtData.HistoryAction.EXTEND,
                        loan.getItemId(), loan.getCount(), newRate, (int)extraDays, 0, false));
                PacketDistributor.sendToPlayer(player,
                        new ExtendResultPacket(true,
                                String.format("Extended %s +%.0fd, rate %.0f%% (cost %d XP)",
                                        itemName, extraDays, newRate * 100, xpCost)));
            } else {
                int playerXP = player.totalExperience;
                PacketDistributor.sendToPlayer(player,
                        new ExtendResultPacket(false,
                                String.format("Need %d XP for %s, have %d", xpCost, itemName, playerXP)));
            }
            SyncPlayerDebtPacket.syncToPlayer(player);
        });
    }
}
