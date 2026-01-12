package com.keystone.tactics.upgrades;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.UpgradeComponent;
import com.keystone.tactics.models.GameState;

/**
 * Sharpened Strikes upgrade.
 * Your next 3 attacks deal +1 bonus damage.
 */
public class SharpenedStrikesUpgrade implements Upgrade {

    @Override
    public String getName() {
        return "Sharpened Strikes";
    }

    @Override
    public String getDescription() {
        return "Your next 3 attacks deal +1 bonus damage";
    }

    @Override
    public UpgradeTier getTier() {
        return UpgradeTier.COMMON;
    }

    @Override
    public void apply(GameState gameState) {
        if (gameState == null || gameState.getEngine() == null) return;

        for (Entity entity : gameState.getUnitsByFaction(FactionComponent.Faction.PLAYER)) {
            UpgradeComponent upgradeComp = entity.getComponent(UpgradeComponent.class);
            if (upgradeComp == null) {
                upgradeComp = new UpgradeComponent();
                entity.add(upgradeComp);
            }

            upgradeComp.sharpenedStrikesCharges = 3;
        }
    }
}

