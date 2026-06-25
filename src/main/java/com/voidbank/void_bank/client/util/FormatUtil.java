package com.voidbank.void_bank.client.util;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

public class FormatUtil {

	/**
	 * Formats an item count for display, using the item's max stack size.
	 * Non-stackable items (maxStackSize=1) return the plain count.
	 * Stackable items return i18n-aware formats like "7 stk" or "7 stk + 6",
	 * omitting zero parts: "448 (7 stk)" not "448 (7 stk + 0)".
	 */
	public static String formatItemCount(int count, Item item) {
		int maxStackSize = item != null ? item.getDefaultInstance().getMaxStackSize() : 64;
		return formatItemCount(count, maxStackSize);
	}

	public static String formatItemCount(int count, int maxStackSize) {
		if (maxStackSize <= 1) return String.valueOf(count);
		int stk = count / maxStackSize;
		int rem = count % maxStackSize;
		if (stk == 0 && rem == 0) return "0";
		if (stk == 0) return String.valueOf(rem);
		String stkStr = Component.translatable("gui.void_bank.fmt_stacks", stk).getString();
		if (rem == 0) return stkStr;
		return stkStr + " + " + rem;
	}
}
