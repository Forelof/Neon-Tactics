package com.keystone.tactics.interfaces;

import com.badlogic.ashley.core.Entity;

import java.util.List;
import java.util.Optional;

/**
 * Entity-first target abstraction. Targets may represent an Entity, a list of Entities, or coordinates.
 */
public interface Target {
    /** Return the ECS Entity associated with this target, or null if none. */
    Entity entity();

    /** If this target represents a group of entities, return them; otherwise an empty list. */
    default List<Entity> entities() { return List.of(); }

    /**
     * Coordinate accessors for tile-based targets. Return null when the target is not coordinate-based.
     */
    default Integer getX() { return null; }
    default Integer getY() { return null; }

    /** Convenience: return coordinates as an Optional pair when available. */
    default Optional<int[]> getCoordinates() {
        Integer x = getX();
        Integer y = getY();
        if (x == null || y == null) return Optional.empty();
        return Optional.of(new int[]{x, y});
    }
}
