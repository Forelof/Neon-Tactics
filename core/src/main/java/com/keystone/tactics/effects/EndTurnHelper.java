package com.keystone.tactics.effects;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.IgnoreNextEndTurnComponent;
import com.keystone.tactics.components.StatsComponent;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Utility class for handling turn-ending logic with support for the
 * IgnoreNextEndTurnComponent buff that allows abilities to not end turns.
 */
public class EndTurnHelper {
    private static final Logger LOGGER = Logger.getLogger(EndTurnHelper.class.getName());

    private EndTurnHelper() {}

    /**
     * Attempts to end the turn for a user entity.
     * If the entity has IgnoreNextEndTurnComponent, the buff is consumed
     * and the turn does NOT end (allowing another action).
     *
     * @param userEntity The entity whose turn might end
     */
    public static void endTurnForUser(Entity userEntity) {
        if (userEntity == null) return;

        IgnoreNextEndTurnComponent ignoreBuff = userEntity.getComponent(IgnoreNextEndTurnComponent.class);
        if (ignoreBuff != null && !ignoreBuff.consumed) {
            ignoreBuff.consumed = true;
            userEntity.remove(IgnoreNextEndTurnComponent.class);

            if (LOGGER.isLoggable(Level.INFO)) {
                LOGGER.info("IgnoreNextEndTurn buff consumed - turn continues!");
            }

            return;
        }

        StatsComponent sc = userEntity.getComponent(StatsComponent.class);
        if (sc != null) {
            sc.hasAttacked = true;
        }

    }
}

