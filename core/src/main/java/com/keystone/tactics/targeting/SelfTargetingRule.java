package com.keystone.tactics.targeting;

import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.targets.UnitTarget;
import com.keystone.tactics.interfaces.TargetingRule;
import com.keystone.tactics.models.GameState;
import com.badlogic.ashley.core.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Targets the user themselves.
 */
public class SelfTargetingRule implements TargetingRule {
    @Override
    public List<Target> findTargets(Entity user, GameState state) {
        List<Target> results = new ArrayList<>();
        if (user != null) results.add(new UnitTarget(user));
        return results;
    }
}
