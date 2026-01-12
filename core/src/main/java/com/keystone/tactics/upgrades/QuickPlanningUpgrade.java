package com.keystone.tactics.upgrades;

import com.keystone.tactics.models.GameState;
import com.keystone.tactics.utilities.UpgradeApplicator;

/**
 * Quick Planning upgrade.
 * Start the next wave with +1 AP on all units.
 */
public class QuickPlanningUpgrade implements Upgrade {

    @Override
    public String getName() {
        return "Quick Planning";
    }

    @Override
    public String getDescription() {
        return "Start the next wave with +1 AP on all units";
    }

    @Override
    public UpgradeTier getTier() {
        return UpgradeTier.RARE;
    }

    @Override
    public void apply(GameState gameState) {
        if (gameState == null || gameState.getEngine() == null) return;

        UpgradeApplicator.modifyStatsForAllUnits(gameState, stats -> {
            stats.currentAP = Math.min(stats.maxAP + 1, stats.maxAP + 1);
        });
    }
}

