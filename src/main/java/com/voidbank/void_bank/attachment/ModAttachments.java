package com.voidbank.void_bank.attachment;

import com.voidbank.void_bank.data.PlayerDebtData;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, "void_bank");

    public static final Supplier<AttachmentType<PlayerDebtData>> PLAYER_DEBT =
            ATTACHMENT_TYPES.register("player_debt",
                    () -> AttachmentType.serializable(PlayerDebtData::new)
                            .copyOnDeath()
                            .build());
}
