package com.keystone.tactics.effects;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.IgnoreNextEndTurnComponent;
import com.keystone.tactics.components.StatsComponent;
import com.keystone.tactics.interfaces.Effect;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.models.GameState;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Enhanced AP giving effect that:
 * 1. Allows temporary AP above maxAP (not capped)
 * 2. Grants a buff that prevents the next ability from ending the target's turn
 *
 * This enables combos like: Focus ally → Ally attacks twice in one turn
 */
public class EnhancedGiveAPEffect implements Effect {
    private static final Logger LOGGER = Logger.getLogger(EnhancedGiveAPEffect.class.getName());

    private final int apAmount;
    private final boolean preventNextEndTurn;
    private final boolean endsTurn;

    /**
     * Create enhanced AP giving effect.
     *
     * @param apAmount Amount of AP to give (can exceed maxAP)
     * @param preventNextEndTurn If true, target's next ability won't end their turn
     * @param endsTurn If true, user's turn ends after casting
     */
    public EnhancedGiveAPEffect(int apAmount, boolean preventNextEndTurn, boolean endsTurn) {
        this.apAmount = apAmount;
        this.preventNextEndTurn = preventNextEndTurn;
        this.endsTurn = endsTurn;
    }

    @Override
    public void apply(Entity userEntity, Target target, GameState state) {
        if (target == null) return;

        Entity targetEntity = target.entity();
        if (targetEntity == null) return;

        StatsComponent targetStats = targetEntity.getComponent(StatsComponent.class);
        if (targetStats == null) return;

        int oldAP = targetStats.currentAP;
        targetStats.currentAP = targetStats.currentAP + apAmount;

        boolean wasExhausted = targetStats.hasAttacked;
        targetStats.hasAttacked = false;

        if (LOGGER.isLoggable(Level.FINE)) {
            LOGGER.fine(String.format("Enhanced AP boost: gave %d AP to ally (had %d, now %d, max %d) | Reset turn state: %s",
                apAmount, oldAP, targetStats.currentAP, targetStats.maxAP,
                wasExhausted ? "was exhausted, now active" : "already active"));
        }

        if (preventNextEndTurn) {
            IgnoreNextEndTurnComponent existing = targetEntity.getComponent(IgnoreNextEndTurnComponent.class);
            if (existing != null) {
                targetEntity.remove(IgnoreNextEndTurnComponent.class);
            }

            targetEntity.add(new IgnoreNextEndTurnComponent());

            if (LOGGER.isLoggable(Level.FINE)) {
                LOGGER.fine("Granted 'Ignore Next End Turn' buff - next ability won't end turn");
            }
        }

        if (endsTurn && userEntity != null) {
            EndTurnHelper.endTurnForUser(userEntity);
        }
    }
}

