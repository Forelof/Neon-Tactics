package com.keystone.tactics.interfaces;

import com.keystone.tactics.models.GameState;
import com.badlogic.ashley.core.Entity;

/**
 * ECS-first Effect: applies changes directly to Entities and the ECS-backed GameState.
 */
public interface Effect {
    void apply(Entity userEntity, Target target, GameState state);
}
