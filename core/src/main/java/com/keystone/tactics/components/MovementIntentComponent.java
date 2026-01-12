package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;

/**
 * Component indicating an entity intends to move to a target position.
 * Used for both voluntary movement (consumes AP) and forced movement like knockback.
 */
public class MovementIntentComponent implements Component {
    public int targetX;
    public int targetY;

    /**
     * If true, this is forced movement (knockback, teleport, etc) that bypasses AP checks.
     * Forced movement does not consume AP and ignores movement restrictions.
     */
    public boolean forced;

    public MovementIntentComponent(int x, int y) {
        this.targetX = x;
        this.targetY = y;
        this.forced = false;
    }

    public MovementIntentComponent(int x, int y, boolean forced) {
        this.targetX = x;
        this.targetY = y;
        this.forced = forced;
    }
}

