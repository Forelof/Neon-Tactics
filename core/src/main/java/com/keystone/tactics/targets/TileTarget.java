package com.keystone.tactics.targets;

import com.keystone.tactics.interfaces.Target;
import com.badlogic.ashley.core.Entity;

/**
 * TileTarget represents a coordinate on the grid. ECS-first: no domain Unit usage.
 */
public class TileTarget implements Target {
    private final int x;
    private final int y;

    public TileTarget(int x, int y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public Entity entity() { return null; }

    @Override
    public Integer getX() { return x; }
    @Override
    public Integer getY() { return y; }

}
