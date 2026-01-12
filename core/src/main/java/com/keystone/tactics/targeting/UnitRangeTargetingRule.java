package com.keystone.tactics.targeting;

import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.interfaces.TargetingRule;
import com.keystone.tactics.models.GameState;
import com.badlogic.ashley.core.Entity;
import java.util.List;

/**
 * Selects unit targets within a given Manhattan range from the user.
 */
public class UnitRangeTargetingRule implements TargetingRule {
    private final int range;
    private final boolean includeAllies;
    private final boolean includeEnemies;
    private final boolean includeSelf;

    public UnitRangeTargetingRule(int range, boolean includeAllies, boolean includeEnemies, boolean includeSelf) {
        this.range = Math.max(0, range);
        this.includeAllies = includeAllies;
        this.includeEnemies = includeEnemies;
        this.includeSelf = includeSelf;
    }

    @Override
    public List<Target> findTargets(Entity userEntity, GameState state) {
        return UnitRangeTargetFinder.findTargets(userEntity, state, range, includeAllies, includeEnemies, includeSelf);
    }
}
