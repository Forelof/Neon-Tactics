package com.keystone.tactics.utilities;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.RoleComponent;
import com.keystone.tactics.components.StatsComponent;
import com.keystone.tactics.models.GameState;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Utility class for applying stat modifications to units during upgrades.
 * Centralizes repeated patterns across upgrade implementations.
 *
 * This class eliminates ~180 lines of duplicated code across 20+ upgrade classes
 * by providing reusable methods for common stat modification patterns.
 */
public class UpgradeApplicator {

    private UpgradeApplicator() {}

    /**
     * Modify stats for all player units.
     *
     * @param gameState The game state containing all entities
     * @param modifier Consumer function that modifies a StatsComponent
     *
     * @example
     * <pre>
     * UpgradeApplicator.modifyStatsForAllUnits(gameState, stats -> {
     *     stats.maxHP += 3;
     *     stats.hp += 3;
     * });
     * </pre>
     */
    public static void modifyStatsForAllUnits(GameState gameState, Consumer<StatsComponent> modifier) {
        List<Entity> playerUnits = gameState.getUnitsByFaction(FactionComponent.Faction.PLAYER);
        for (Entity unit : playerUnits) {
            StatsComponent stats = unit.getComponent(StatsComponent.class);
            if (stats != null) {
                modifier.accept(stats);
            }
        }
    }

    /**
     * Modify stats for player units matching a specific role.
     *
     * @param gameState The game state containing all entities
     * @param role The role to filter by (e.g., SUPPORT, STRIKER)
     * @param modifier Consumer function that modifies a StatsComponent
     *
     * @example
     * <pre>
     * UpgradeApplicator.modifyStatsForRole(gameState, RoleComponent.Role.SUPPORT, stats -> {
     *     stats.maxHP += 2;
     *     stats.hp += 2;
     * });
     * </pre>
     */
    public static void modifyStatsForRole(GameState gameState, RoleComponent.Role role, Consumer<StatsComponent> modifier) {
        List<Entity> playerUnits = gameState.getUnitsByFaction(FactionComponent.Faction.PLAYER);
        for (Entity unit : playerUnits) {
            RoleComponent roleComp = unit.getComponent(RoleComponent.class);
            if (roleComp != null && roleComp.role == role) {
                StatsComponent stats = unit.getComponent(StatsComponent.class);
                if (stats != null) {
                    modifier.accept(stats);
                }
            }
        }
    }

    /**
     * Check if any player unit matches a specific role.
     * Useful for canApply() checks in role-specific upgrades.
     *
     * @param gameState The game state containing all entities
     * @param role The role to check for
     * @return true if at least one player unit has the specified role
     *
     * @example
     * <pre>
     * public boolean canApply(GameState gameState) {
     *     return UpgradeApplicator.hasUnitWithRole(gameState, RoleComponent.Role.SUPPORT);
     * }
     * </pre>
     */
    public static boolean hasUnitWithRole(GameState gameState, RoleComponent.Role role) {
        List<Entity> playerUnits = gameState.getUnitsByFaction(FactionComponent.Faction.PLAYER);
        for (Entity unit : playerUnits) {
            RoleComponent roleComp = unit.getComponent(RoleComponent.class);
            if (roleComp != null && roleComp.role == role) {
                return true;
            }
        }
        return false;
    }

    /**
     * Modify stats for player units matching a custom predicate.
     * Most flexible method for complex filtering logic.
     *
     * @param gameState The game state containing all entities
     * @param predicate Filter predicate to determine which units to modify
     * @param modifier Consumer function that modifies a StatsComponent
     *
     * @example
     * <pre>
     * // Modify units with HP below 50%
     * UpgradeApplicator.modifyStatsWhere(gameState,
     *     entity -> {
     *         StatsComponent stats = entity.getComponent(StatsComponent.class);
     *         return stats != null && stats.hp < stats.maxHP / 2;
     *     },
     *     stats -> stats.hp = stats.maxHP
     * );
     * </pre>
     */
    public static void modifyStatsWhere(GameState gameState, Predicate<Entity> predicate, Consumer<StatsComponent> modifier) {
        List<Entity> playerUnits = gameState.getUnitsByFaction(FactionComponent.Faction.PLAYER);
        for (Entity unit : playerUnits) {
            if (predicate.test(unit)) {
                StatsComponent stats = unit.getComponent(StatsComponent.class);
                if (stats != null) {
                    modifier.accept(stats);
                }
            }
        }
    }
}

