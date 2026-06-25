package com.voidbank.void_bank.neoforge;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.network.*;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = VoidBank.MODID, bus = EventBusSubscriber.Bus.MOD)
public class NetworkHandler {

    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(VoidBank.MODID);

        registrar.playToServer(BorrowItemPacket.TYPE, BorrowItemPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer p) BorrowItemPacket.handle(packet, p);
                }));
        registrar.playToServer(RepayLoanPacket.TYPE, RepayLoanPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer p) RepayLoanPacket.handle(packet, p);
                }));
        registrar.playToServer(ExtendLoanPacket.TYPE, ExtendLoanPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer p) ExtendLoanPacket.handle(packet, p);
                }));
        registrar.playToServer(RequestAllDebtsPacket.TYPE, RequestAllDebtsPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer p) AllDebtsDataPacket.handleRequest(packet, p);
                }));
        registrar.playToServer(RequestPlayerDebtSyncPacket.TYPE, RequestPlayerDebtSyncPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer p) RequestPlayerDebtSyncPacket.handle(packet, p);
                }));

        registrar.playToClient(SyncPlayerDebtPacket.TYPE, SyncPlayerDebtPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> SyncPlayerDebtPacket.handleClient(packet)));
        registrar.playToClient(AllDebtsDataPacket.TYPE, AllDebtsDataPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> AllDebtsDataPacket.handleClient(packet)));
        registrar.playToClient(RepayResultPacket.TYPE, RepayResultPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> RepayResultPacket.handleClient(packet)));
        registrar.playToClient(ExtendResultPacket.TYPE, ExtendResultPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> ExtendResultPacket.handleClient(packet)));
    }
}
