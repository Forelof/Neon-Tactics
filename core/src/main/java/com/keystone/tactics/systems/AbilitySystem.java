package com.keystone.tactics.systems;

import com.badlogic.ashley.core.*;
import com.badlogic.ashley.utils.ImmutableArray;
import com.keystone.tactics.components.AbilityComponent;
import com.keystone.tactics.components.UnitReferenceComponent;
import com.keystone.tactics.components.AbilityIntentComponent;
import com.keystone.tactics.interfaces.Ability;
import com.keystone.tactics.models.GameState;

import java.util.logging.Level;
import java.util.logging.Logger;

public class AbilitySystem extends EntitySystem {
    private static final Logger LOGGER = Logger.getLogger(AbilitySystem.class.getName());

    private ImmutableArray<Entity> entities;
    private final ComponentMapper<AbilityIntentComponent> im = ComponentMapper.getFor(AbilityIntentComponent.class);
    private final ComponentMapper<AbilityComponent> am = ComponentMapper.getFor(AbilityComponent.class);

    private final GameState gameState;

    public AbilitySystem(GameState gameState) {
        this.gameState = gameState;
    }

    @Override
    public void addedToEngine(Engine engine) {
        entities = engine.getEntitiesFor(Family.all(AbilityComponent.class, UnitReferenceComponent.class).get());
    }

    @Override
    public void update(float deltaTime) {
        if (entities == null) return;
        for (Entity e : entities) {
            if (e == null) continue;
            processEntityIntentSafe(e);
        }
    }

    private void processEntityIntentSafe(Entity e) {
        if (e == null) return;
        try {
            processEntityIntent(e);
        } catch (RuntimeException ex) {
            LOGGER.log(Level.FINE, "Unhandled exception while processing intent for entity", ex);
        }
    }

    private void processEntityIntent(Entity e) {
        if (e == null) return;
        AbilityIntentComponent intent = im.get(e);
        Ability ability = resolveValidAbility(e, intent);
        if (ability == null) return;

        try {
            ability.execute(e, intent.target, gameState);

            deductAP(e, ability.costAP());
        } catch (Exception ex) {
            LOGGER.log(Level.FINE, "Ability execution failed", ex);
        }

        e.remove(AbilityIntentComponent.class);
    }

    private void deductAP(Entity e, int apCost) {
        if (e == null || apCost <= 0) return;
        var sc = e.getComponent(com.keystone.tactics.components.StatsComponent.class);
        if (sc != null) {
            if (gameState != null && gameState.isUpgradeActive("efficient_casting")) {
                com.keystone.tactics.components.UpgradeComponent upgradeComp =
                    e.getComponent(com.keystone.tactics.components.UpgradeComponent.class);

                if (upgradeComp != null && !upgradeComp.usedEfficientCastingThisWave) {
                    upgradeComp.usedEfficientCastingThisWave = true;
                    LOGGER.info("Efficient Casting: First ability is free (0 AP cost)");
                    return;
                }
            }

            sc.currentAP = Math.max(0, sc.currentAP - apCost);
            LOGGER.log(Level.FINE, "Deducted {0} AP, remaining: {1}",
                new Object[]{apCost, sc.currentAP});
        }
    }

    private Ability resolveValidAbility(Entity e, AbilityIntentComponent intent) {
        if (intent == null) return null;
        Ability ability = intent.ability;
        if (ability == null) {
            e.remove(AbilityIntentComponent.class);
            return null;
        }
        if (!isAbilityAllowed(e, ability)) {
            e.remove(AbilityIntentComponent.class);
            return null;
        }
        return ability;
    }

    private boolean isAbilityAllowed(Entity e, Ability ability) {
        if (e == null || ability == null) return false;
        AbilityComponent ac = am.get(e);
        if (ac == null || ac.abilities == null) return false;
        for (Ability a : ac.abilities) {
            if (a == ability) return true;
        }
        return false;
    }
}
