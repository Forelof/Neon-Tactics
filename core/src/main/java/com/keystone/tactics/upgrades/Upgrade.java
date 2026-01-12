package com.keystone.tactics.upgrades;

import com.keystone.tactics.models.GameState;

/**
 * Interface for all upgrades in the roguelike progression system.
 * Upgrades are presented after each wave and modify ECS components.
 */
public interface Upgrade {
    /**
     * Get the display name of this upgrade.
     */
    String getName();

    /**
     * Get the description of what this upgrade does.
     */
    String getDescription();

    /**
     * Get the rarity/tier of this upgrade.
     */
    UpgradeTier getTier();

    /**
     * Apply this upgrade to the game state.
     * This may modify squad-wide components, specific units, or game mechanics.
     *
     * @param gameState The current game state
     */
    void apply(GameState gameState);

    /**
     * Check if this upgrade can be applied (e.g., prerequisites met).
     *
     * @param gameState The current game state
     * @return true if the upgrade can be applied
     */
    default boolean canApply(GameState gameState) {
        return true;
    }
}

