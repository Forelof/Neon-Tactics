package com.keystone.tactics.upgrades;

import com.keystone.tactics.models.GameState;

/**
 * Emergency Barrier upgrade.
 * The first time an ally drops below 50% HP, they gain Shield 3 for 8 turns.
 */
public class EmergencyBarrierUpgrade implements Upgrade {

    @Override
    public String getName() {
        return "Emergency Barrier";
    }

    @Override
    public String getDescription() {
        return "The first time an ally drops below 50% HP, they gain Shield 3 for 8 turns";
    }

    @Override
    public UpgradeTier getTier() {
        return UpgradeTier.RARE;
    }

    @Override
    public void apply(GameState gameState) {
        if (gameState == null) return;
        gameState.setUpgradeActive("emergency_barrier", true);
    }
}

