package com.keystone.tactics.upgrades;

import com.keystone.tactics.models.GameState;

/**
 * Efficient Casting upgrade.
 * The first ability each unit uses each wave costs 0 AP.
 */
public class EfficientCastingUpgrade implements Upgrade {

    @Override
    public String getName() {
        return "Efficient Casting";
    }

    @Override
    public String getDescription() {
        return "The first ability each unit uses each wave costs 0 AP";
    }

    @Override
    public UpgradeTier getTier() {
        return UpgradeTier.RARE;
    }

    @Override
    public void apply(GameState gameState) {
        if (gameState == null) return;
        gameState.setUpgradeActive("efficient_casting", true);
    }
}

