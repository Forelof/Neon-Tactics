package com.keystone.tactics.upgrades;

import com.keystone.tactics.models.GameState;

/**
 * Runner's Mark upgrade.
 * Enemies hit by Runner take +1 damage from the next attack they receive.
 */
public class RunnersMarkUpgrade implements Upgrade {

    @Override
    public String getName() {
        return "Runner's Mark";
    }

    @Override
    public String getDescription() {
        return "Enemies hit by Runner take +1 damage from the next attack they receive";
    }

    @Override
    public UpgradeTier getTier() {
        return UpgradeTier.RARE;
    }

    @Override
    public void apply(GameState gameState) {
        if (gameState == null) return;
        gameState.setUpgradeActive("runners_mark", true);
    }
}

