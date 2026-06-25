package com.voidbank.void_bank.network;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.attachment.ModAttachments;
import com.voidbank.void_bank.client.screen.VoidBankScreen;
import com.voidbank.void_bank.data.LoanRecord;
import com.voidbank.void_bank.data.PlayerDebtData;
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

public record SyncPlayerDebtPacket(List<DebtSnapshot> debts, List<ResourceLocation> borrowHistory,
                                     List<HistorySnapshot> history) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SyncPlayerDebtPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VoidBank.MODID, "sync_player_debt"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPlayerDebtPacket> STREAM_CODEC =
            StreamCodec.composite(
                    DebtSnapshot.STREAM_CODEC.apply(ByteBufCodecs.list()), SyncPlayerDebtPacket::debts,
                    ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), SyncPlayerDebtPacket::borrowHistory,
                    HistorySnapshot.STREAM_CODEC.apply(ByteBufCodecs.list()), SyncPlayerDebtPacket::history,
                    SyncPlayerDebtPacket::new
            );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void syncToPlayer(ServerPlayer player) {
        var d = player.getData(ModAttachments.PLAYER_DEBT);
        List<DebtSnapshot> ds = new ArrayList<>();
        for (LoanRecord l : d.getLoans()) ds.add(DebtSnapshot.fromLoan(l));
        List<HistorySnapshot> hs = new ArrayList<>();
        for (PlayerDebtData.HistoryEntry e : d.getHistory())
            hs.add(new HistorySnapshot(e.gameTime(), e.action().name(), e.itemId(),
                    e.count(), e.rate(), e.days(), e.penaltyItems(), e.penaltyWithXP()));
        PacketDistributor.sendToPlayer(player, new SyncPlayerDebtPacket(ds, new ArrayList<>(d.getBorrowHistory()), hs));
    }

    public static void handleClient(SyncPlayerDebtPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            if (mc.player == null) return;
            var d = mc.player.getData(ModAttachments.PLAYER_DEBT);
            List<LoanRecord> nl = new ArrayList<>();
            for (DebtSnapshot s : pkt.debts) nl.add(s.toLoan());
            d.replaceAllLoans(nl);
            d.replaceBorrowHistory(pkt.borrowHistory);
            List<PlayerDebtData.HistoryEntry> nh = new ArrayList<>();
            for (HistorySnapshot s : pkt.history)
                nh.add(new PlayerDebtData.HistoryEntry(s.gameTime,
                        PlayerDebtData.HistoryAction.valueOf(s.action), s.itemId,
                        s.count, s.rate, s.days, s.penaltyItems, s.penaltyWithXP));
            d.replaceHistory(nh);
            if (mc.screen instanceof VoidBankScreen sc) sc.refreshDebts();
        });
    }

    // ─── History snapshot ─────────────────────────────────────

    public record HistorySnapshot(long gameTime, String action, ResourceLocation itemId,
                                   int count, double rate, int days, int penaltyItems, boolean penaltyWithXP) {
        public static final StreamCodec<RegistryFriendlyByteBuf, HistorySnapshot> STREAM_CODEC =
                new StreamCodec<>() {
                    @Override public HistorySnapshot decode(RegistryFriendlyByteBuf b) {
                        return new HistorySnapshot(ByteBufCodecs.VAR_LONG.decode(b),
                                ByteBufCodecs.STRING_UTF8.decode(b), ResourceLocation.STREAM_CODEC.decode(b),
                                ByteBufCodecs.VAR_INT.decode(b), ByteBufCodecs.DOUBLE.decode(b),
                                ByteBufCodecs.VAR_INT.decode(b), ByteBufCodecs.VAR_INT.decode(b),
                                ByteBufCodecs.BOOL.decode(b));
                    }
                    @Override public void encode(RegistryFriendlyByteBuf b, HistorySnapshot s) {
                        ByteBufCodecs.VAR_LONG.encode(b, s.gameTime);
                        ByteBufCodecs.STRING_UTF8.encode(b, s.action);
                        ResourceLocation.STREAM_CODEC.encode(b, s.itemId);
                        ByteBufCodecs.VAR_INT.encode(b, s.count);
                        ByteBufCodecs.DOUBLE.encode(b, s.rate);
                        ByteBufCodecs.VAR_INT.encode(b, s.days);
                        ByteBufCodecs.VAR_INT.encode(b, s.penaltyItems);
                        ByteBufCodecs.BOOL.encode(b, s.penaltyWithXP);
                    }
                };
    }

    // ─── Debt snapshot ────────────────────────────────────────

    public record DebtSnapshot(ResourceLocation itemId, int count, long borrowGameTime,
                               double dailyRate, double deadlineDays, double extraDays,
                               int borrowDays, double penaltyBase, int tier,
                               boolean extended, int extensionCount) {
        public static final StreamCodec<RegistryFriendlyByteBuf, DebtSnapshot> STREAM_CODEC =
                new StreamCodec<>() {
                    @Override public DebtSnapshot decode(RegistryFriendlyByteBuf buf) {
                        return new DebtSnapshot(ResourceLocation.STREAM_CODEC.decode(buf),
                                ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_LONG.decode(buf),
                                ByteBufCodecs.DOUBLE.decode(buf), ByteBufCodecs.DOUBLE.decode(buf),
                                ByteBufCodecs.DOUBLE.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                                ByteBufCodecs.DOUBLE.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                                ByteBufCodecs.BOOL.decode(buf), ByteBufCodecs.VAR_INT.decode(buf));
                    }
                    @Override public void encode(RegistryFriendlyByteBuf buf, DebtSnapshot snap) {
                        ResourceLocation.STREAM_CODEC.encode(buf, snap.itemId);
                        ByteBufCodecs.VAR_INT.encode(buf, snap.count);
                        ByteBufCodecs.VAR_LONG.encode(buf, snap.borrowGameTime);
                        ByteBufCodecs.DOUBLE.encode(buf, snap.dailyRate);
                        ByteBufCodecs.DOUBLE.encode(buf, snap.deadlineDays);
                        ByteBufCodecs.DOUBLE.encode(buf, snap.extraDays);
                        ByteBufCodecs.VAR_INT.encode(buf, snap.borrowDays);
                        ByteBufCodecs.DOUBLE.encode(buf, snap.penaltyBase);
                        ByteBufCodecs.VAR_INT.encode(buf, snap.tier);
                        ByteBufCodecs.BOOL.encode(buf, snap.extended);
                        ByteBufCodecs.VAR_INT.encode(buf, snap.extensionCount);
                    }
                };

        public static DebtSnapshot fromLoan(LoanRecord loan) {
            return new DebtSnapshot(loan.getItemId(), loan.getCount(), loan.getBorrowGameTime(),
                    loan.getDailyRate(), loan.getDeadlineDays(), loan.getExtraDays(),
                    (int) loan.getOriginalDeadlineDays(), loan.getPenaltyBase(), loan.getTier(),
                    loan.isExtended(), loan.getExtensionCount());
        }

        public LoanRecord toLoan() {
            double originalDeadline = deadlineDays - extraDays;
            LoanRecord record = new LoanRecord(itemId, count, borrowGameTime, dailyRate, originalDeadline, penaltyBase, tier);
            if (extended && extraDays > 0) record.markExtended(dailyRate, extraDays);
            if (extended && extensionCount > 0)
                for (int i = record.getExtensionCount(); i < extensionCount; i++) record.markExtended(dailyRate, 0);
            return record;
        }
    }
}
