package com.keystone.tactics.upgrades;

import com.keystone.tactics.models.GameState;

/**
 * Chain Reaction upgrade.
 * AOE abilities deal +1 splash damage to all affected enemies.
 */
public class ChainReactionUpgrade implements Upgrade {

    @Override
    public String getName() {
        return "Chain Reaction";
    }

    @Override
    public String getDescription() {
        return "AOE abilities deal +1 splash damage to all affected enemies";
    }

    @Override
    public UpgradeTier getTier() {
        return UpgradeTier.RARE;
    }

    @Override
    public void apply(GameState gameState) {
        if (gameState == null) return;
        gameState.setUpgradeActive("chain_reaction", true);
    }
}

