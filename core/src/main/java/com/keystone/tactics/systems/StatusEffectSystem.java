package com.keystone.tactics.systems;

import com.badlogic.ashley.core.*;
import com.badlogic.ashley.utils.ImmutableArray;
import com.keystone.tactics.components.StatusComponent;
import com.keystone.tactics.components.UnitReferenceComponent;
import com.keystone.tactics.models.GameState;

/**
 * StatusEffectSystem ticks status effects on entities that have a StatusComponent and UnitReferenceComponent.
 * For each StatusEffect: applies onTick effects, decrements duration, applies onExpire when needed, and
 * removes expired effects from the component. Domain Unit no longer stores statusEffects, so we don't mirror removals.
 */
public class StatusEffectSystem extends EntitySystem {
    private ImmutableArray<Entity> entities;
    private final ComponentMapper<StatusComponent> scm = ComponentMapper.getFor(StatusComponent.class);

    private final GameState gameState;

    public StatusEffectSystem(GameState gameState) {
        this.gameState = gameState;
    }

    @Override
    public void addedToEngine(Engine engine) {
        entities = engine.getEntitiesFor(Family.all(StatusComponent.class, UnitReferenceComponent.class).get());
    }

    @Override
    public void update(float deltaTime) {
    }

    /**
     * Apply on-tick effects, decrement durations, apply on-expire effects, and remove expired effects for all entities.
     * This should be called at the start of a turn (or end depending on design) to progress timed effects.
     */
    public void tickAll() {
        if (entities == null) return;
        for (Entity e : entities) {
            StatusComponent sc = scm.get(e);
            if (sc == null || sc.statusEffects == null || sc.statusEffects.isEmpty()) continue;
            StatusEffectProcessor.processEntity(sc, e, gameState);
        }
    }

    /**
     * Apply any on-end-of-turn effects for the given entity's status effects (does not decrement duration).
     */
    public void applyEndOfTurnEffectsForEntity(Entity e) {
        if (e == null) return;
        StatusComponent sc = scm.get(e);
        if (sc == null) return;
        StatusEffectProcessor.applyEndOfTurnEffects(sc, e, gameState);
    }
}
