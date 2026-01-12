package com.keystone.tactics.targeting;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.components.UnitReferenceComponent;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.interfaces.TargetingRule;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.targets.UnitTarget;
import com.keystone.tactics.utilities.TargetFinderUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Targeting rule that finds all allied units within a specified range.
 * Used for support abilities that target friendly units.
 */
public class AllyTargetingRule implements TargetingRule {

    private final int range;

    public AllyTargetingRule(int range) {
        this.range = range;
    }

    @Override
    public List<Target> findTargets(Entity userEntity, GameState state) {
        if (userEntity == null || state == null || state.getEngine() == null) {
            return List.of();
        }

        PositionComponent userPos = userEntity.getComponent(PositionComponent.class);
        FactionComponent userFaction = userEntity.getComponent(FactionComponent.class);

        if (userPos == null || userFaction == null) {
            return List.of();
        }

        List<Target> targets = new ArrayList<>();

        ImmutableArray<Entity> units = state.getEngine().getEntitiesFor(
            Family.all(PositionComponent.class, UnitReferenceComponent.class).get()
        );

        for (Entity candidate : units) {
            if (candidate == userEntity) continue;

            FactionComponent candidateFaction = candidate.getComponent(FactionComponent.class);
            if (candidateFaction == null || candidateFaction.faction != userFaction.faction) {
                continue;
            }

            int distance = TargetFinderUtils.manhattanDistance(userEntity, candidate);
            if (distance >= 0 && distance <= range) {
                targets.add(new UnitTarget(candidate));
            }
        }

        return targets;
    }
}

