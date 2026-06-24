package com.voidbank.void_bank.network;

import com.voidbank.void_bank.VoidBank;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = VoidBank.MODID, bus = EventBusSubscriber.Bus.MOD)
public class NetworkHandler {

    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(VoidBank.MODID);

        registrar.playToServer(
                BorrowItemPacket.TYPE,
                BorrowItemPacket.STREAM_CODEC,
                BorrowItemPacket::handle
        );
        registrar.playToServer(
                RepayLoanPacket.TYPE,
                RepayLoanPacket.STREAM_CODEC,
                RepayLoanPacket::handle
        );
        registrar.playToServer(
                ExtendLoanPacket.TYPE,
                ExtendLoanPacket.STREAM_CODEC,
                ExtendLoanPacket::handle
        );
        registrar.playToServer(
                RequestAllDebtsPacket.TYPE,
                RequestAllDebtsPacket.STREAM_CODEC,
                AllDebtsDataPacket::handleRequest
        );
        registrar.playToServer(
                RequestPlayerDebtSyncPacket.TYPE,
                RequestPlayerDebtSyncPacket.STREAM_CODEC,
                RequestPlayerDebtSyncPacket::handle
        );
        registrar.playToClient(
                AllDebtsDataPacket.TYPE,
                AllDebtsDataPacket.STREAM_CODEC,
                AllDebtsDataPacket::handleClient
        );
        registrar.playToClient(
                SyncPlayerDebtPacket.TYPE,
                SyncPlayerDebtPacket.STREAM_CODEC,
                SyncPlayerDebtPacket::handleClient
        );
        registrar.playToClient(
                RepayResultPacket.TYPE,
                RepayResultPacket.STREAM_CODEC,
                RepayResultPacket::handleClient
        );
        registrar.playToClient(
                ExtendResultPacket.TYPE,
                ExtendResultPacket.STREAM_CODEC,
                ExtendResultPacket::handleClient
        );
    }
}
