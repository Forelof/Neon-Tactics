package com.keystone.tactics.interfaces;

import com.keystone.tactics.models.GameState;
import com.badlogic.ashley.core.Entity;
import java.util.List;

/**
 * ECS-first Ability interface: abilities operate on Ashley Entities and the ECS-only GameState.
 */
public interface Ability {
    String name();
    int costAP();

    /** Can the provided entity use this ability in the given state? */
    boolean canUse(Entity userEntity, GameState state);

    /** Return valid targets (entity- or coordinate-based) for the given entity. */
    List<Target> getValidTargets(Entity userEntity, GameState state);

    /** Execute the ability for the given entity and target. */
    void execute(Entity userEntity, Target target, GameState state);

    /** Whether using this ability should end the user's turn. */
    default boolean endsTurnOnUse() { return false; }
}
