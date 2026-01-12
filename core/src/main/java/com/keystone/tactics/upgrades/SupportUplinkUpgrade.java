package com.keystone.tactics.upgrades;

import com.keystone.tactics.models.GameState;

/**
 * Support Uplink upgrade.
 * Whenever Support uses an ability on an ally, that ally gains +1 damage on their next attack.
 */
public class SupportUplinkUpgrade implements Upgrade {

    @Override
    public String getName() {
        return "Support Uplink";
    }

    @Override
    public String getDescription() {
        return "Whenever Support uses an ability on an ally, that ally gains +1 damage on their next attack";
    }

    @Override
    public UpgradeTier getTier() {
        return UpgradeTier.RARE;
    }

    @Override
    public void apply(GameState gameState) {
        if (gameState == null) return;
        gameState.setUpgradeActive("support_uplink", true);
    }
}

