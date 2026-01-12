package com.keystone.tactics.targeting;

import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.interfaces.TargetingRule;
import com.keystone.tactics.models.GameState;
import com.badlogic.ashley.core.Entity;
import java.util.List;

/**
 * Delegates single-enemy selection to SingleEnemyTargetFinder to keep complexity low.
 */
public class SingleEnemyTargetingRule implements TargetingRule {
    public List<Target> findTargets(Entity userEntity, GameState state) {
        return SingleEnemyTargetFinder.findTargets(userEntity, state);
    }
}
