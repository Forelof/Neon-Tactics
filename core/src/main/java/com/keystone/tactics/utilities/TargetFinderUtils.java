package com.keystone.tactics.utilities;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.PositionComponent;

import java.util.List;
import java.util.Optional;

/**
 * Utility class for target finding and distance calculations.
 * Centralizes repeated patterns across targeting rules and AI systems.
 *
 * This class provides null-safe distance calculations and filtering methods
 * to simplify target selection logic throughout the codebase.
 */
public class TargetFinderUtils {

    private TargetFinderUtils() {}

    /**
     * Get position component of an entity safely.
     *
     * @param entity The entity to get position from
     * @return Optional containing PositionComponent, or empty if entity lacks position
     *
     * @example
     * <pre>
     * Optional&lt;PositionComponent&gt; pos = TargetFinderUtils.getPosition(entity);
     * if (pos.isPresent()) {
     *     int x = pos.get().x;
     *     int y = pos.get().y;
     * }
     * </pre>
     */
    public static Optional<PositionComponent> getPosition(Entity entity) {
        if (entity == null) return Optional.empty();
        return Optional.ofNullable(entity.getComponent(PositionComponent.class));
    }

    /**
     * Calculate Manhattan distance (grid distance) between two entities.
     * Manhattan distance is the sum of absolute differences in x and y coordinates.
     *
     * @param a First entity
     * @param b Second entity
     * @return Manhattan distance, or -1 if either entity lacks PositionComponent
     *
     * @example
     * <pre>
     * int distance = TargetFinderUtils.manhattanDistance(attacker, target);
     * if (distance >= 0 && distance <= weaponRange) {
     *     // Target is in range
     * }
     * </pre>
     */
    public static int manhattanDistance(Entity a, Entity b) {
        if (a == null || b == null) return -1;

        PositionComponent posA = a.getComponent(PositionComponent.class);
        PositionComponent posB = b.getComponent(PositionComponent.class);

        if (posA == null || posB == null) return -1;

        return Math.abs(posB.x - posA.x) + Math.abs(posB.y - posA.y);
    }

    /**
     * Calculate Manhattan distance between an entity and grid coordinates.
     * Useful for checking distance to specific tiles.
     *
     * @param entity The entity
     * @param targetX Target grid X coordinate
     * @param targetY Target grid Y coordinate
     * @return Manhattan distance, or -1 if entity lacks PositionComponent
     */
    public static int manhattanDistance(Entity entity, int targetX, int targetY) {
        if (entity == null) return -1;

        PositionComponent pos = entity.getComponent(PositionComponent.class);
        if (pos == null) return -1;

        return Math.abs(targetX - pos.x) + Math.abs(targetY - pos.y);
    }

    /**
     * Find all entities within specified range of source entity.
     * Uses Manhattan distance for range calculation.
     *
     * @param source The source entity to measure from
     * @param candidates List of candidate entities to filter
     * @param maxRange Maximum range (inclusive)
     * @return List of entities within range (excludes entities with invalid distance)
     *
     * @example
     * <pre>
     * List&lt;Entity&gt; targets = TargetFinderUtils.findUnitsWithinRange(
     *     attacker, allEnemies, weaponRange
     * );
     * </pre>
     */
    public static List<Entity> findUnitsWithinRange(Entity source, List<Entity> candidates, int maxRange) {
        if (source == null || candidates == null) {
            return List.of();
        }

        return candidates.stream()
            .filter(candidate -> {
                int distance = manhattanDistance(source, candidate);
                return distance >= 0 && distance <= maxRange;
            })
            .toList();
    }

    /**
     * Find all entities of a specific faction within range.
     * Combines faction filtering with range checking.
     *
     * @param source The source entity to measure from
     * @param candidates List of candidate entities to filter
     * @param maxRange Maximum range (inclusive)
     * @param faction Faction to filter by (e.g., PLAYER or ENEMY)
     * @return List of entities matching faction and within range
     *
     * @example
     * <pre>
     * // Find all enemies within 3 tiles
     * List&lt;Entity&gt; nearbyEnemies = TargetFinderUtils.findUnitsWithinRange(
     *     player, allUnits, 3, FactionComponent.Faction.ENEMY
     * );
     * </pre>
     */
    public static List<Entity> findUnitsWithinRange(Entity source, List<Entity> candidates,
                                                     int maxRange, FactionComponent.Faction faction) {
        if (source == null || candidates == null || faction == null) {
            return List.of();
        }

        return candidates.stream()
            .filter(candidate -> {
                FactionComponent fc = candidate.getComponent(FactionComponent.class);
                return fc != null && fc.faction == faction;
            })
            .filter(candidate -> {
                int distance = manhattanDistance(source, candidate);
                return distance >= 0 && distance <= maxRange;
            })
            .toList();
    }

    /**
     * Find the nearest entity from a list of candidates.
     *
     * @param source The source entity to measure from
     * @param candidates List of candidate entities
     * @return Optional containing nearest entity, or empty if no valid candidates
     *
     * @example
     * <pre>
     * Optional&lt;Entity&gt; nearest = TargetFinderUtils.findNearest(aiUnit, playerUnits);
     * if (nearest.isPresent()) {
     *     // Attack or move toward nearest player
     * }
     * </pre>
     */
    public static Optional<Entity> findNearest(Entity source, List<Entity> candidates) {
        if (source == null || candidates == null || candidates.isEmpty()) {
            return Optional.empty();
        }

        Entity nearest = null;
        int minDistance = Integer.MAX_VALUE;

        for (Entity candidate : candidates) {
            int distance = manhattanDistance(source, candidate);
            if (distance >= 0 && distance < minDistance) {
                minDistance = distance;
                nearest = candidate;
            }
        }

        return Optional.ofNullable(nearest);
    }

    /**
     * Find the nearest entity of a specific faction.
     *
     * @param source The source entity to measure from
     * @param candidates List of candidate entities
     * @param faction Faction to filter by
     * @return Optional containing nearest entity of specified faction
     */
    public static Optional<Entity> findNearest(Entity source, List<Entity> candidates,
                                               FactionComponent.Faction faction) {
        if (source == null || candidates == null || faction == null) {
            return Optional.empty();
        }

        List<Entity> factioned = candidates.stream()
            .filter(candidate -> {
                FactionComponent fc = candidate.getComponent(FactionComponent.class);
                return fc != null && fc.faction == faction;
            })
            .toList();

        return findNearest(source, factioned);
    }

    /**
     * Check if two entities are adjacent (distance = 1).
     *
     * @param a First entity
     * @param b Second entity
     * @return true if entities are exactly 1 tile apart
     */
    public static boolean areAdjacent(Entity a, Entity b) {
        return manhattanDistance(a, b) == 1;
    }

    /**
     * Check if an entity is within range of a target position.
     *
     * @param entity The entity to check
     * @param targetX Target grid X coordinate
     * @param targetY Target grid Y coordinate
     * @param maxRange Maximum range (inclusive)
     * @return true if entity is within range of target position
     */
    public static boolean isWithinRange(Entity entity, int targetX, int targetY, int maxRange) {
        int distance = manhattanDistance(entity, targetX, targetY);
        return distance >= 0 && distance <= maxRange;
    }
}

