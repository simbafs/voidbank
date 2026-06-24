package com.voidbank.void_bank.network;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.attachment.ModAttachments;
import com.voidbank.void_bank.bank.LoanManager;
import com.voidbank.void_bank.data.LoanRecord;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Packet sent from client to server to repay a loan at the given index
 */
public record RepayLoanPacket(int loanIndex) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RepayLoanPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VoidBank.MODID, "repay_loan"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RepayLoanPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, RepayLoanPacket::loanIndex,
                    RepayLoanPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RepayLoanPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;

            var debtData = player.getData(ModAttachments.PLAYER_DEBT);
            if (packet.loanIndex < 0 || packet.loanIndex >= debtData.getLoans().size()) {
                PacketDistributor.sendToPlayer(player,
                        new RepayResultPacket(false, "Invalid loan index."));
                return;
            }

            LoanRecord loan = debtData.getLoans().get(packet.loanIndex);
            ResourceLocation itemId = loan.getItemId();
            int totalDue = loan.getTotalDue(player.serverLevel().getGameTime());
            int playerCount = LoanManager.countItemsInInventory(player, itemId);

            var item = BuiltInRegistries.ITEM.get(itemId);
            String itemName = item != null ? item.getDescription().getString() : itemId.toString();

            boolean ok = LoanManager.repayLoan(player, debtData, packet.loanIndex);

            if (ok) {
                PacketDistributor.sendToPlayer(player,
                        new RepayResultPacket(true, "Repaid " + totalDue + " " + itemName + "."));
            } else {
                String detail = String.format(
                        "Need %d %s, you have %d (x%d @ %.0f%%/d \u00d7 %.1fd)",
                        totalDue, itemName, playerCount,
                        loan.getCount(), loan.getDailyRate() * 100,
                        loan.getDaysElapsed(player.serverLevel().getGameTime()));
                PacketDistributor.sendToPlayer(player,
                        new RepayResultPacket(false, detail));
            }

            SyncPlayerDebtPacket.syncToPlayer(player);
        });
    }
}
