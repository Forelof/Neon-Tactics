package com.keystone.tactics.targeting;

import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.targets.UnitTarget;
import com.keystone.tactics.models.GameState;
import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.FactionComponent;

import java.util.ArrayList;
import java.util.List;

/**
 * Helper responsible for finding a single opposing target for a user entity.
 * Kept as a separate class so the public TargetingRule implementation remains small and focused.
 */
public final class SingleEnemyTargetFinder {
    private SingleEnemyTargetFinder() {}

    public static List<Target> findTargets(Entity userEntity, GameState state) {
        if (userEntity == null || state == null) return List.of();

        var userFactionComp = userEntity.getComponent(FactionComponent.class);
        if (userFactionComp == null) return List.of();

        List<Target> targets = new ArrayList<>();

        for (Entity e : state.getUnitsByFaction(FactionComponent.Faction.PLAYER)) {
            if (isValidOpposingTarget(e, userEntity, userFactionComp)) {
                targets.add(new UnitTarget(e));
            }
        }

        for (Entity e : state.getUnitsByFaction(FactionComponent.Faction.ENEMY)) {
            if (isValidOpposingTarget(e, userEntity, userFactionComp)) {
                targets.add(new UnitTarget(e));
            }
        }

        return targets;
    }

    private static boolean isValidOpposingTarget(Entity candidate, Entity userEntity, FactionComponent userFactionComp) {
        if (candidate == null || candidate == userEntity) return false;
        var candFactionComp = candidate.getComponent(FactionComponent.class);
        return candFactionComp != null && candFactionComp.faction != userFactionComp.faction;
    }
}
