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

public record AllDebtsDataPacket(List<PlayerDebtSnapshot> snapshots) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AllDebtsDataPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VoidBank.MODID, "all_debts_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AllDebtsDataPacket> STREAM_CODEC =
            StreamCodec.composite(
                    PlayerDebtSnapshot.STREAM_CODEC.apply(ByteBufCodecs.list()),
                    AllDebtsDataPacket::snapshots,
                    AllDebtsDataPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Server-side: handle RequestAllDebtsPacket by collecting all players' debts */
    public static void handleRequest(RequestAllDebtsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) return;

            if (!sender.hasPermissions(2)) {
                PacketDistributor.sendToPlayer(sender, new AllDebtsDataPacket(List.of()));
                return;
            }

            var server = sender.getServer();
            if (server == null) return;

            List<PlayerDebtSnapshot> snapshots = new ArrayList<>();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                var debtData = player.getData(ModAttachments.PLAYER_DEBT);
                List<LoanInfo> loans = new ArrayList<>();
                long gameTime = player.serverLevel().getGameTime();

                for (LoanRecord loan : debtData.getLoans()) {
                    loans.add(new LoanInfo(
                            loan.getItemId(),
                            loan.getCount(),
                            loan.getDailyRate(),
                            String.valueOf((int)loan.getOriginalDeadlineDays()) + "d",
                            loan.getDaysElapsed(gameTime),
                            loan.getDeadlineDays()
                    ));
                }

                snapshots.add(new PlayerDebtSnapshot(player.getName().getString(), loans));
            }

            PacketDistributor.sendToPlayer(sender, new AllDebtsDataPacket(snapshots));
        });
    }

    /** Client-side: receive debug data and pass to the open VoidBankScreen */
    public static void handleClient(AllDebtsDataPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof VoidBankScreen screen) {
                screen.receiveAllDebtsData(packet);
            }
        });
    }

    public record PlayerDebtSnapshot(String playerName, List<LoanInfo> loans) {
        public static final StreamCodec<RegistryFriendlyByteBuf, PlayerDebtSnapshot> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, PlayerDebtSnapshot::playerName,
                        LoanInfo.STREAM_CODEC.apply(ByteBufCodecs.list()), PlayerDebtSnapshot::loans,
                        PlayerDebtSnapshot::new
                );
    }

    public record LoanInfo(ResourceLocation itemId, int count, double dailyRate,
                           String planName, double daysElapsed, double deadlineDays) {
        public static final StreamCodec<RegistryFriendlyByteBuf, LoanInfo> STREAM_CODEC =
                StreamCodec.composite(
                        ResourceLocation.STREAM_CODEC, LoanInfo::itemId,
                        ByteBufCodecs.VAR_INT, LoanInfo::count,
                        ByteBufCodecs.DOUBLE, LoanInfo::dailyRate,
                        ByteBufCodecs.STRING_UTF8, LoanInfo::planName,
                        ByteBufCodecs.DOUBLE, LoanInfo::daysElapsed,
                        ByteBufCodecs.DOUBLE, LoanInfo::deadlineDays,
                        LoanInfo::new
                );
    }
}
