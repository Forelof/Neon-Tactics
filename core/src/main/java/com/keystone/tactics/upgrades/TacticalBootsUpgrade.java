package com.keystone.tactics.upgrades;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.UpgradeComponent;
import com.keystone.tactics.models.GameState;

/**
 * Tactical Boots upgrade.
 * All units gain +1 movement range for their next movement.
 */
public class TacticalBootsUpgrade implements Upgrade {

    @Override
    public String getName() {
        return "Tactical Boots";
    }

    @Override
    public String getDescription() {
        return "All units gain +1 movement range for their next movement";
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

            upgradeComp.tacticalBootsMovementBonus = 1;
        }
    }
}

