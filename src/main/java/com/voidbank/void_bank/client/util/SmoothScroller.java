package com.voidbank.void_bank.client.util;

import net.minecraft.util.Mth;

/**
 * Simplified LerpedFloat for smooth animated scrolling.
 * Ticks toward a target value with configurable speed each tick.
 */
public class SmoothScroller {
    private float currentValue;
    private float targetValue;
    private final float speed;

    public SmoothScroller(float speed) {
        this.speed = speed;
    }

    public void tick() {
        currentValue = Mth.lerp(speed, currentValue, targetValue);
    }

    public void setTarget(float target) {
        this.targetValue = target;
    }

    public float getTarget() {
        return targetValue;
    }

    public void jumpTo(float value) {
        this.currentValue = value;
        this.targetValue = value;
    }

    public float getValue(float partialTicks) {
        float next = Mth.lerp(speed, currentValue, targetValue);
        return Mth.lerp(partialTicks, currentValue, next);
    }

    public boolean settled() {
        return Mth.equal(currentValue, targetValue);
    }
}
