package com.voidbank.void_bank.data;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.HashSet;
import java.util.Set;

public class DenylistConfig {
    public static final TagKey<Item> DENYLISTED = ItemTags.create(ResourceLocation.fromNamespaceAndPath("void_bank", "denylisted"));
    public static final TagKey<Item> ALLOWLISTED = ItemTags.create(ResourceLocation.fromNamespaceAndPath("void_bank", "allowlisted"));

    public static boolean isDenylisted(ItemStack stack) {
        return stack.is(DENYLISTED);
    }

    public static boolean isAllowlisted(ItemStack stack) {
        return stack.is(ALLOWLISTED);
    }

    public static boolean isAllowed(ItemStack stack) {
        if (isDenylisted(stack)) return false;
        if (isAllowlisted(stack)) return true;
        return true;
    }
}
