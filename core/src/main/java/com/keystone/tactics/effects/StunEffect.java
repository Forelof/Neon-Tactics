package com.keystone.tactics.effects;

import com.keystone.tactics.interfaces.Effect;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.models.StatusEffect;
import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.StatusComponent;
import com.keystone.tactics.components.StatsComponent;

import java.util.logging.Logger;

/**
 * StunEffect applies a STUN status to the target entity, preventing them from taking actions.
 * A stunned entity will have their currentAP set to 0 for the duration of the stun.
 */
public class StunEffect implements Effect {
    private static final Logger LOGGER = Logger.getLogger(StunEffect.class.getName());

    private final int duration;

    /**
     * Creates a StunEffect with the specified duration.
     * @param duration Number of turns the stun lasts
     */
    public StunEffect(int duration) {
        this.duration = duration;
    }

    @Override
    public void apply(Entity userEntity, Target target, GameState state) {
        if (target == null) {
            LOGGER.warning("StunEffect: target is null");
            return;
        }

        Entity targetEntity = target.entity();
        if (targetEntity == null) {
            LOGGER.warning("StunEffect: target entity is null");
            return;
        }

        if (LOGGER.isLoggable(java.util.logging.Level.FINE)) {
            LOGGER.fine(String.format("Applying STUN to entity %s for %d turns",
                targetEntity, duration));
        }

        StatusComponent statusComponent = targetEntity.getComponent(StatusComponent.class);
        if (statusComponent == null) {
            statusComponent = new StatusComponent();
            targetEntity.add(statusComponent);
        }

        StatusEffect stunStatus = new StatusEffect(StatusEffectType.STUN, duration, 0);
        statusComponent.statusEffects.add(stunStatus);

        StatsComponent statsComponent = targetEntity.getComponent(StatsComponent.class);
        if (statsComponent != null) {
            statsComponent.currentAP = 0;
            if (LOGGER.isLoggable(java.util.logging.Level.FINE)) {
                LOGGER.fine(String.format("Set AP to 0 for stunned entity (max %d)",
                    statsComponent.maxAP));
            }
        }
    }

    public int getDuration() {
        return duration;
    }
}

