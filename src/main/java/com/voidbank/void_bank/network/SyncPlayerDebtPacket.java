package com.voidbank.void_bank.network;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.attachment.ModAttachments;
import com.voidbank.void_bank.client.screen.VoidBankScreen;
import com.voidbank.void_bank.data.LoanRecord;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Server → Client: syncs a player's full debt list to their client.
 * Sent after any server-side debt mutation (borrow, repay, extend).
 */
public record SyncPlayerDebtPacket(List<DebtSnapshot> debts) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SyncPlayerDebtPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VoidBank.MODID, "sync_player_debt"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPlayerDebtPacket> STREAM_CODEC =
            StreamCodec.composite(
                    DebtSnapshot.STREAM_CODEC.apply(ByteBufCodecs.list()),
                    SyncPlayerDebtPacket::debts,
                    SyncPlayerDebtPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Convenience: build and send to a player from their current attachment data. */
    public static void syncToPlayer(ServerPlayer player) {
        var debtData = player.getData(ModAttachments.PLAYER_DEBT);
        List<DebtSnapshot> snapshots = new ArrayList<>();
        for (LoanRecord loan : debtData.getLoans()) {
            snapshots.add(DebtSnapshot.fromLoan(loan));
        }
        PacketDistributor.sendToPlayer(player, new SyncPlayerDebtPacket(snapshots));
    }

    /** Client-side: replace local PlayerDebtData with the server's version. */
    public static void handleClient(SyncPlayerDebtPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            var debtData = mc.player.getData(ModAttachments.PLAYER_DEBT);
            List<LoanRecord> newLoans = new ArrayList<>();
            for (DebtSnapshot snap : packet.debts) {
                newLoans.add(snap.toLoan());
            }
            debtData.replaceAllLoans(newLoans);

            // Trigger screen refresh if open
            if (mc.screen instanceof VoidBankScreen screen) {
                screen.refreshDebts();
            }
        });
    }

    // ─── Snapshot record ──────────────────────────────────────

    public record DebtSnapshot(ResourceLocation itemId, int count, long borrowGameTime,
                               double dailyRate, double deadlineDays, double extraDays,
                               String planName, boolean extended, int extensionCount) {
        public static final StreamCodec<RegistryFriendlyByteBuf, DebtSnapshot> STREAM_CODEC =
                new StreamCodec<>() {
                    @Override
                    public DebtSnapshot decode(RegistryFriendlyByteBuf buf) {
                        return new DebtSnapshot(
                                ResourceLocation.STREAM_CODEC.decode(buf),
                                ByteBufCodecs.VAR_INT.decode(buf),
                                ByteBufCodecs.VAR_LONG.decode(buf),
                                ByteBufCodecs.DOUBLE.decode(buf),
                                ByteBufCodecs.DOUBLE.decode(buf),
                                ByteBufCodecs.DOUBLE.decode(buf),
                                ByteBufCodecs.STRING_UTF8.decode(buf),
                                ByteBufCodecs.BOOL.decode(buf),
                                ByteBufCodecs.VAR_INT.decode(buf)
                        );
                    }

                    @Override
                    public void encode(RegistryFriendlyByteBuf buf, DebtSnapshot snap) {
                        ResourceLocation.STREAM_CODEC.encode(buf, snap.itemId);
                        ByteBufCodecs.VAR_INT.encode(buf, snap.count);
                        ByteBufCodecs.VAR_LONG.encode(buf, snap.borrowGameTime);
                        ByteBufCodecs.DOUBLE.encode(buf, snap.dailyRate);
                        ByteBufCodecs.DOUBLE.encode(buf, snap.deadlineDays);
                        ByteBufCodecs.DOUBLE.encode(buf, snap.extraDays);
                        ByteBufCodecs.STRING_UTF8.encode(buf, snap.planName);
                        ByteBufCodecs.BOOL.encode(buf, snap.extended);
                        ByteBufCodecs.VAR_INT.encode(buf, snap.extensionCount);
                    }
                };

        public static DebtSnapshot fromLoan(LoanRecord loan) {
            return new DebtSnapshot(
                    loan.getItemId(), loan.getCount(), loan.getBorrowGameTime(),
                    loan.getDailyRate(), loan.getDeadlineDays(),
                    loan.getExtraDays(),
                    loan.getPlan().name(),
                    loan.isExtended(), loan.getExtensionCount()
            );
        }

        public LoanRecord toLoan() {
            LoanRecord.LoanPlan plan = LoanRecord.LoanPlan.valueOf(planName);
            double originalDeadline = deadlineDays - extraDays;
            LoanRecord record = new LoanRecord(itemId, count, borrowGameTime, dailyRate, originalDeadline, plan);
            if (extended && extraDays > 0) {
                record.markExtended(dailyRate, extraDays);
                // markExtended increments extensionCount, but we already have the correct count
                // from the snapshot, so just set it directly after
            }
            if (extended && extensionCount > 0) {
                // Ensure extension state matches
                for (int i = record.getExtensionCount(); i < extensionCount; i++) {
                    record.markExtended(dailyRate, 0);
                }
            }
            return record;
        }
    }
}
