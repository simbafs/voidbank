package com.voidbank.void_bank.item;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems("void_bank");

    public static final DeferredItem<VoidBankLedgerItem> VOID_BANK_LEDGER =
            ITEMS.register("void_bank_ledger",
                    () -> new VoidBankLedgerItem(new Item.Properties().stacksTo(1)));
}
