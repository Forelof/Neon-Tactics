package com.keystone.tactics.targeting;

import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.targets.UnitTarget;
import com.keystone.tactics.models.GameState;
import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.utilities.DistanceUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Helper that implements unit-range selection logic so the public TargetingRule can remain small.
 */
public final class UnitRangeTargetFinder {
    private UnitRangeTargetFinder() { }

    public static List<Target> findTargets(Entity userEntity, GameState state, int range,
                                           boolean includeAllies, boolean includeEnemies, boolean includeSelf) {
        List<Target> results = new ArrayList<>();
        if (userEntity == null || state == null) return results;

        var upc = userEntity.getComponent(com.keystone.tactics.components.PositionComponent.class);
        if (upc == null) return results;

        var playerEnts = state.getUnitsByFaction(com.keystone.tactics.components.FactionComponent.Faction.PLAYER);
        var enemyEnts = state.getUnitsByFaction(com.keystone.tactics.components.FactionComponent.Faction.ENEMY);

        Params params = new Params(userEntity, upc, includeAllies, includeEnemies, includeSelf, range);
        addFromEntities(results, playerEnts, params);
        addFromEntities(results, enemyEnts, params);

        return results;
    }

        private record Params(Entity userEntity, PositionComponent upc, boolean includeAllies, boolean includeEnemies,
                              boolean includeSelf, int range) {
    }

    private static void addFromEntities(List<Target> results, List<Entity> list, Params params) {
        if (list == null) return;
        for (Entity e : list) {
            // Single continuation point: evaluate acceptance predicate once
            if (!shouldAddCandidate(e, params)) continue;
            results.add(new UnitTarget(e));
        }
    }

    private static boolean shouldAddCandidate(Entity candidate, Params params) {
        if (candidate == null) return false;
        if (!params.includeSelf && candidate == params.userEntity) return false;

        var pc = candidate.getComponent(com.keystone.tactics.components.PositionComponent.class);
        if (pc == null || params.upc == null) return false;
        if (!isWithinRange(params.upc, pc, params.range)) return false;

        return isAcceptedByFaction(candidate, params.userEntity, params.includeAllies, params.includeEnemies);
    }

    private static boolean isWithinRange(com.keystone.tactics.components.PositionComponent a,
                                         com.keystone.tactics.components.PositionComponent b, int range) {
        return DistanceUtils.manhattan(a.x, a.y, b.x, b.y) <= range;
    }

    private static boolean isAcceptedByFaction(Entity candidate, Entity userEntity, boolean includeAllies, boolean includeEnemies) {
        var ofc = candidate.getComponent(com.keystone.tactics.components.FactionComponent.class);
        var ufc = userEntity.getComponent(com.keystone.tactics.components.FactionComponent.class);
        if (ofc != null && ufc != null) {
            if (ofc.faction == ufc.faction) return includeAllies;
            return includeEnemies;
        }
        return includeAllies || includeEnemies;
    }
}
