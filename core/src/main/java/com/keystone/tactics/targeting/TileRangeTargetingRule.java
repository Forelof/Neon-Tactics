package com.keystone.tactics.targeting;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.interfaces.TargetingRule;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.systems.GridSystem;
import com.keystone.tactics.targets.TileTarget;
import com.keystone.tactics.utilities.TargetFinderUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Targeting rule that finds all tiles within a specified range.
 * Used for area-targeting abilities (grenades, teleport, etc).
 * Includes both occupied and unoccupied tiles.
 */
public class TileRangeTargetingRule implements TargetingRule {

    private final int range;

    public TileRangeTargetingRule(int range) {
        this.range = range;
    }

    @Override
    public List<Target> findTargets(Entity userEntity, GameState state) {
        if (userEntity == null || state == null || state.getEngine() == null) {
            return List.of();
        }

        PositionComponent userPos = userEntity.getComponent(PositionComponent.class);
        if (userPos == null) {
            return List.of();
        }

        List<Target> targets = new ArrayList<>();
        GridSystem gridSystem = state.getEngine().getSystem(GridSystem.class);

        if (gridSystem == null) {
            return targets;
        }

        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) {
                int distance = TargetFinderUtils.manhattanDistance(userEntity, x, y);

                if (distance < 0 || distance > range || distance == 0) {
                    continue;
                }

                if (isValidTargetTile(x, y, gridSystem)) {
                    targets.add(new TileTarget(x, y));
                }
            }
        }

        return targets;
    }

    private boolean isValidTargetTile(int x, int y, GridSystem gridSystem) {
        Entity tileEntity = gridSystem.getTileEntity(x, y);
        if (tileEntity == null) return false;

        var tileComp = tileEntity.getComponent(com.keystone.tactics.components.TileComponent.class);
        return tileComp != null && tileComp.walkable;
    }
}

