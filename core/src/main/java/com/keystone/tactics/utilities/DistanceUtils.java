package com.keystone.tactics.utilities;

/**
 * Small collection of distance helpers used by targeting and movement logic.
 * Keep these utility methods deterministic and free of side-effects.
 */
public final class DistanceUtils {
    private DistanceUtils() {}

    /** Manhattan (L1) distance between two integer grid coordinates. */
    public static int manhattan(int x1, int y1, int x2, int y2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2);
    }

}

