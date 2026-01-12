package com.keystone.tactics.upgrades;

import com.keystone.tactics.models.GameState;

/**
 * Overload Rounds upgrade.
 * Ranged attacks apply Vulnerable 1 for 1 turn.
 *
 * Note: Implementation requires tracking in DamageEffect to apply Vulnerable
 * when ranged attacks hit. The flag is stored in UpgradeComponent.
 */
public class OverloadRoundsUpgrade implements Upgrade {

    @Override
    public String getName() {
        return "Overload Rounds";
    }

    @Override
    public String getDescription() {
        return "Ranged attacks apply Vulnerable 1 for 1 turn";
    }

    @Override
    public UpgradeTier getTier() {
        return UpgradeTier.COMMON;
    }

    @Override
    public void apply(GameState gameState) {
        if (gameState == null || gameState.getEngine() == null) return;

        gameState.setUpgradeActive("overload_rounds", true);
    }
}

