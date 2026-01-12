package com.keystone.tactics.effects;

import com.keystone.tactics.interfaces.Effect;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.models.StatusEffect;
import com.badlogic.ashley.core.Entity;

/**
 * Applies a StatusEffect to the target entity. Operates on ECS components directly.
 */
public class StatusEffectApply implements Effect {
    private final StatusEffect statusEffect;

    public StatusEffectApply(StatusEffect statusEffect) { this.statusEffect = statusEffect; }

    @Override
    public void apply(Entity userEntity, Target target, GameState state) {
        if (target == null || statusEffect == null) return;
        Entity ent = target.entity();
        if (ent != null) {
            com.keystone.tactics.components.StatusComponent sc = ent.getComponent(com.keystone.tactics.components.StatusComponent.class);
            if (sc == null) {
                sc = new com.keystone.tactics.components.StatusComponent();
                ent.add(sc);
            }

            StatusEffect effectCopy = new StatusEffect(
                statusEffect.getType(),
                statusEffect.getDuration(),
                statusEffect.getMagnitude(),
                statusEffect.getOnTickEffect(),
                statusEffect.getOnExpireEffect(),
                statusEffect.getOnEndOfTurnEffect()
            );

            sc.statusEffects.add(effectCopy);
            return;
        }
        if (state != null) state.applyStatusToTarget(target, statusEffect);
    }
}
