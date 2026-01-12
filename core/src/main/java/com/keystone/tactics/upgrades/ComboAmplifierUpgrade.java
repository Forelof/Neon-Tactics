package com.keystone.tactics.upgrades;

import com.keystone.tactics.models.GameState;

/**
 * Combo Amplifier upgrade.
 * If an enemy is hit by two different units in the same turn, they take +2 bonus damage.
 */
public class ComboAmplifierUpgrade implements Upgrade {

    @Override
    public String getName() {
        return "Combo Amplifier";
    }

    @Override
    public String getDescription() {
        return "If an enemy is hit by two different units in the same turn, they take +2 bonus damage";
    }

    @Override
    public UpgradeTier getTier() {
        return UpgradeTier.LEGENDARY;
    }

    @Override
    public void apply(GameState gameState) {
        if (gameState == null) return;
        gameState.setUpgradeActive("combo_amplifier", true);
    }
}

