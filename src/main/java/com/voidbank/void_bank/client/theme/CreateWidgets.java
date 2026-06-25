package com.voidbank.void_bank.client.theme;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Reusable Create-style widget rendering helpers. */
public final class CreateWidgets {
    private CreateWidgets() {}

    /** Draw a Create-style button with border, shadow, and hover/pressed states. */
    public static void drawButton(GuiGraphics g, int x, int y, int w, int h,
                                   String text, Font font, boolean hovered, boolean pressed) {
        // Shadow
        g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x66000000);
        // Border — light top/left, dark bottom/right (invert on press for inset look)
        int bl = pressed ? CreateColors.BTN_PRESSED : CreateColors.BORDER_LIGHT;
        int bd = pressed ? CreateColors.BTN_PRESSED : CreateColors.BTN_ACTIVE;
        g.fill(x, y, x + w, y + 1, bl);
        g.fill(x, y, x + 1, y + h, bl);
        g.fill(x, y + h - 1, x + w, y + h, bd);
        g.fill(x + w - 1, y, x + w, y + h, bd);
        // Fill
        int fill;
        if (pressed) fill = CreateColors.BTN_PRESSED;
        else if (hovered) fill = CreateColors.BTN_HOVER;
        else fill = CreateColors.BTN_IDLE;
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        if (hovered && !pressed) {
            g.fillGradient(x + 1, y + 1, x + w - 1, y + h / 2, 0x22FFFFFF, 0x00000000);
        }
        // Text
        int tw = font.width(text);
        int ty = y + (h - 8) / 2;
        int tc = hovered || pressed ? CreateColors.TEXT_BRIGHT : CreateColors.TEXT_SECONDARY;
        g.drawString(font, text, x + (w - tw) / 2, ty, tc);
    }

    /** Draw a Create-style raised panel with border (light top/left, dark bottom/right). */
    public static void drawPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, CreateColors.PANEL);
        g.fill(x, y, x + w, y + 1, CreateColors.BORDER_LIGHT);
        g.fill(x, y + h - 1, x + w, y + h, CreateColors.BORDER_DARK);
        g.fill(x, y, x + 1, y + h, CreateColors.BORDER_LIGHT);
        g.fill(x + w - 1, y, x + w, y + h, CreateColors.BORDER_DARK);
    }

    /** Draw an inset/depressed panel (inverted border — used for input fields, grooves). */
    public static void drawInsetPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, CreateColors.PANEL);
        g.fill(x, y, x + w, y + 1, CreateColors.BORDER_DARK);
        g.fill(x, y + h - 1, x + w, y + h, CreateColors.BORDER_LIGHT);
        g.fill(x, y, x + 1, y + h, CreateColors.BORDER_DARK);
        g.fill(x + w - 1, y, x + w, y + h, CreateColors.BORDER_LIGHT);
    }

    /** Draw a single inventory-slot border (raised slot, dark interior). */
    public static void drawItemSlot(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + 1, CreateColors.BORDER_DARK);
        g.fill(x, y + h - 1, x + w, y + h, CreateColors.BORDER_LIGHT);
        g.fill(x, y, x + 1, y + h, CreateColors.BORDER_DARK);
        g.fill(x + w - 1, y, x + w, y + h, CreateColors.BORDER_LIGHT);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, CreateColors.SLIDER_TRACK);
    }

    /** Draw a header bar with brass-tinted background and accent underline. */
    public static void drawHeaderBar(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, CreateColors.OVERLAY_HEADER);
        g.fill(x, y + h - 1, x + w, y + h, CreateColors.TEXT_ACCENT);
    }

    /** Draw a horizontal mechanical groove divider (1px dark over 1px light inverted). */
    public static void drawGrooveDivider(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 1, CreateColors.BORDER_DARK);
        g.fill(x, y + 1, x + w, y + 2, CreateColors.BORDER_LIGHT);
    }

    /**
     * Draw a mechanical slider with inset track groove, brass progress fill,
     * raised knob, and optional tick marks.
     */
    public static void drawSlider(GuiGraphics g, int x, int y, int w, int h, float fraction,
                                   boolean hovered, float[] tickFractions) {
        // Track border
        g.fill(x, y, x + w, y + 1, CreateColors.BORDER_DARK);
        g.fill(x, y + h - 1, x + w, y + h, CreateColors.BORDER_LIGHT);
        g.fill(x, y, x + 1, y + h, CreateColors.BORDER_DARK);
        g.fill(x + w - 1, y, x + w, y + h, CreateColors.BORDER_LIGHT);
        // Track fill
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, CreateColors.SLIDER_TRACK);
        // Progress fill
        int fw = (int)((w - 2) * fraction);
        if (fw > 0) g.fill(x + 1, y + 2, x + 1 + fw, y + h - 2, CreateColors.SLIDER_FILL);
        // Tick marks
        if (tickFractions != null) {
            for (float tf : tickFractions) {
                int tx = x + 1 + (int)((w - 2) * tf);
                g.fill(tx, y - 1, tx + 1, y + h + 1, CreateColors.BORDER_DARK);
                g.fill(tx, y, tx + 1, y + h, CreateColors.TEXT_MUTED);
            }
        }
        // Knob
        int kx = x + fw - 2;
        int kc = hovered ? CreateColors.SLIDER_KNOB_HOV : CreateColors.SLIDER_KNOB;
        g.fill(kx, y - 1, kx + 6, y + 1, CreateColors.BORDER_DARK);
        g.fill(kx, y + h - 1, kx + 6, y + h + 1, CreateColors.BORDER_LIGHT);
        g.fill(kx - 1, y - 1, kx + 1, y + h + 1, CreateColors.BORDER_DARK);
        g.fill(kx + 5, y - 1, kx + 7, y + h + 1, CreateColors.BORDER_LIGHT);
        g.fill(kx + 1, y, kx + 5, y + h, kc);
        if (hovered) g.fill(kx + 1, y, kx + 5, y + h / 2, 0x33FFFFFF);
    }
}
