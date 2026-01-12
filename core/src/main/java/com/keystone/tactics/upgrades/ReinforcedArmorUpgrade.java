package com.keystone.tactics.upgrades;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.StatusComponent;
import com.keystone.tactics.effects.StatusEffectType;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.models.StatusEffect;

/**
 * Reinforced Armor upgrade.
 * All units gain Shield 1 for the next wave.
 */
public class ReinforcedArmorUpgrade implements Upgrade {

    @Override
    public String getName() {
        return "Reinforced Armor";
    }

    @Override
    public String getDescription() {
        return "All units gain Shield 3 for the next wave";
    }

    @Override
    public UpgradeTier getTier() {
        return UpgradeTier.COMMON;
    }

    @Override
    public void apply(GameState gameState) {
        if (gameState == null || gameState.getEngine() == null) return;

        for (Entity entity : gameState.getUnitsByFaction(FactionComponent.Faction.PLAYER)) {
            StatusComponent statusComp = entity.getComponent(StatusComponent.class);
            if (statusComp == null) {
                statusComp = new StatusComponent();
                entity.add(statusComp);
            }

            StatusEffect shield = new StatusEffect(StatusEffectType.SHIELD, 10, 3);
            statusComp.statusEffects.add(shield);
        }
    }
}

