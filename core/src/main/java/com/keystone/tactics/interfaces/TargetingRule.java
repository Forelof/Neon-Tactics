package com.keystone.tactics.interfaces;

import com.keystone.tactics.models.GameState;
import com.badlogic.ashley.core.Entity;
import java.util.List;

public interface TargetingRule {
    List<Target> findTargets(Entity userEntity, GameState state);
}
