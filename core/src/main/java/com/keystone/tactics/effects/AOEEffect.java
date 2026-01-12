package com.keystone.tactics.effects;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.interfaces.Effect;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.utilities.TargetFinderUtils;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Area of Effect (AOE) effect that applies a sub-effect to all entities within a radius.
 * Can target enemies, allies, or all units within the area.
 */
public class AOEEffect implements Effect {
    private static final Logger LOGGER = Logger.getLogger(AOEEffect.class.getName());

    private final int radius;
    private final Effect subEffect;
    private final TargetFilter filter;
    private final boolean endsTurn;

    public enum TargetFilter {
        ENEMIES,
        ALLIES,
        ALL
    }

    public AOEEffect(int radius, Effect subEffect, TargetFilter filter, boolean endsTurn) {
        this.radius = radius;
        this.subEffect = subEffect;
        this.filter = filter;
        this.endsTurn = endsTurn;
    }

    @Override
    public void apply(Entity userEntity, Target target, GameState state) {
        if (target == null || state == null || state.getEngine() == null) return;

        int centerX, centerY;

        if (target.entity() != null) {
            PositionComponent targetPos = target.entity().getComponent(PositionComponent.class);
            if (targetPos == null) return;
            centerX = targetPos.x;
            centerY = targetPos.y;
        } else if (target.getX() != null && target.getY() != null) {
            centerX = target.getX();
            centerY = target.getY();
        } else {
            return;
        }

        if (state.getEffectRenderer() != null) {
            state.getEffectRenderer().addShockwave(centerX, centerY, radius);
        }

        var userFaction = userEntity != null ?
            userEntity.getComponent(com.keystone.tactics.components.FactionComponent.class) : null;

        ImmutableArray<Entity> entities = state.getEngine().getEntitiesFor(
            Family.all(PositionComponent.class,
                      com.keystone.tactics.components.UnitReferenceComponent.class).get()
        );

        int affectedCount = 0;

        boolean chainReactionActive = state.isUpgradeActive("chain_reaction");

        for (Entity entity : entities) {
            if (entity == null) continue;

            PositionComponent pos = entity.getComponent(PositionComponent.class);
            if (pos == null) continue;

            int distance = TargetFinderUtils.manhattanDistance(entity, centerX, centerY);
            if (distance < 0 || distance > radius) continue;

            if (!matchesFilter(entity, userFaction)) continue;

            if (subEffect != null) {
                Target entityTarget = new Target() {
                    @Override
                    public Entity entity() { return entity; }
                    @Override
                    public Integer getX() { return pos.x; }
                    @Override
                    public Integer getY() { return pos.y; }
                };

                subEffect.apply(userEntity, entityTarget, state);

                if (chainReactionActive && filter == TargetFilter.ENEMIES) {
                    DamageEffect chainReactionBonus = new DamageEffect(1, false);
                    chainReactionBonus.apply(userEntity, entityTarget, state);
                    LOGGER.fine("Chain Reaction: +1 splash damage");
                }

                affectedCount++;
            }
        }

        if (LOGGER.isLoggable(Level.FINE)) {
            LOGGER.fine(String.format("AOE at (%d,%d) radius %d affected %d entities",
                centerX, centerY, radius, affectedCount));
        }

        if (endsTurn && userEntity != null) {
            EndTurnHelper.endTurnForUser(userEntity);
        }
    }

    private boolean matchesFilter(Entity entity,
                                   com.keystone.tactics.components.FactionComponent userFaction) {
        if (filter == TargetFilter.ALL) return true;

        var entityFaction = entity.getComponent(com.keystone.tactics.components.FactionComponent.class);
        if (userFaction == null || entityFaction == null) return false;

        boolean sameFaction = userFaction.faction == entityFaction.faction;

        return (filter == TargetFilter.ALLIES && sameFaction) ||
               (filter == TargetFilter.ENEMIES && !sameFaction);
    }
}

