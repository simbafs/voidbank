package com.voidbank.void_bank.client.widget;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.AbstractContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;

import java.util.ArrayList;
import java.util.List;

/**
 * A container widget that renders its children at a Z-offset,
 * placing them above or below the main screen layer.
 * Based on Create's ScreenOverlay pattern.
 */
public class OverlayWidget extends AbstractContainerEventHandler implements NarratableEntry, Renderable {
    private final List<GuiEventListener> children = new ArrayList<>();
    private final List<Renderable> renderables = new ArrayList<>();
    private final int zOffset;

    public OverlayWidget(int zOffset) {
        this.zOffset = zOffset;
    }

    public <T extends GuiEventListener & Renderable> T add(T child) {
        children.add(child);
        renderables.add(child);
        return child;
    }

    public void clear() {
        children.clear();
        renderables.clear();
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return children;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, zOffset);
        for (Renderable r : renderables) {
            r.render(graphics, mouseX, mouseY, partialTicks);
        }
        graphics.pose().popPose();
    }

    @Override
    public NarrationPriority narrationPriority() {
        return NarrationPriority.NONE;
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
    }
}
