package com.keystone.tactics.models;

/**
 * Enum representing different types of kills for scoring purposes.
 */
public enum KillType {
    NORMAL(100),
    KNOCKBACK(200),
    EXPLOSION(150),
    COLLISION(200);

    private final int basePoints;

    KillType(int basePoints) {
        this.basePoints = basePoints;
    }

    public int getBasePoints() {
        return basePoints;
    }
}

