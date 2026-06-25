package com.voidbank.void_bank.network;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.attachment.ModAttachments;
import com.voidbank.void_bank.bank.DifficultyScorer;
import com.voidbank.void_bank.bank.InterestCalculator;
import com.voidbank.void_bank.bank.LoanManager;
import com.voidbank.void_bank.data.LoanRecord;
import com.voidbank.void_bank.data.PlayerDebtData;
import com.voidbank.void_bank.data.VoidBankConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BorrowItemPacket(ResourceLocation itemId, int count, int days) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BorrowItemPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VoidBank.MODID, "borrow_item"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BorrowItemPacket> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, BorrowItemPacket::itemId,
            ByteBufCodecs.VAR_INT, BorrowItemPacket::count,
            ByteBufCodecs.VAR_INT, BorrowItemPacket::days,
            BorrowItemPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(BorrowItemPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                var item = BuiltInRegistries.ITEM.get(packet.itemId);
                if (item == null) return;
                ItemStack stack = new ItemStack(item);
                double ds = DifficultyScorer.calculateDS(player.serverLevel(), stack);
                int[] maxBorrow = InterestCalculator.getMaxBorrowAmounts(stack.getMaxStackSize());
                int amount = Math.max(1, Math.min(packet.count, maxBorrow[0]));
                int days = Mth.clamp(packet.days, 1, VoidBankConfig.INSTANCE.maxBorrowDays.get());
                LoanRecord loan = LoanManager.createLoan(packet.itemId, amount,
                        player.serverLevel().getGameTime(), ds, days);
                var debtData = player.getData(ModAttachments.PLAYER_DEBT);
                debtData.addLoan(loan);
                debtData.addBorrowHistory(packet.itemId);
                debtData.addHistory(new PlayerDebtData.HistoryEntry(
                        player.serverLevel().getGameTime(), PlayerDebtData.HistoryAction.BORROW,
                        packet.itemId, amount, InterestCalculator.getBaseRate(ds), days, 0, false));
                player.getInventory().add(new ItemStack(item, amount));
                SyncPlayerDebtPacket.syncToPlayer(player);
            }
        });
    }
}
