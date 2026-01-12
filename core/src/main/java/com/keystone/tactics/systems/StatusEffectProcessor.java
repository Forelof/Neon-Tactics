 package com.keystone.tactics.systems;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.StatusComponent;
import com.keystone.tactics.models.StatusEffect;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.targets.UnitTarget;

import java.util.ArrayList;
import java.util.logging.Logger;

/**
 * Helper that encapsulates the per-entity status effect processing logic.
 * Keeping this logic outside of the system reduces the system's method complexity
 * and makes the processing easier to test in isolation.
 */
public final class StatusEffectProcessor {
    private static final Logger LOGGER = Logger.getLogger(StatusEffectProcessor.class.getName());

    private StatusEffectProcessor() { }

    public static void processEntity(StatusComponent sc, Entity e, GameState gameState) {
        if (sc == null || sc.statusEffects == null || sc.statusEffects.isEmpty()) return;

        for (StatusEffect se : new ArrayList<>(sc.statusEffects)) {
            if (se == null) continue;
            applyOnTickSafe(se, e, gameState);
            se.tick();
            if (se.isExpired()) {
                applyOnExpireSafe(se, e, gameState);
                removeStatusSafe(sc, se);
            }
        }
    }

    public static void applyEndOfTurnEffects(StatusComponent sc, Entity e, GameState gameState) {
        if (sc == null || sc.statusEffects == null || sc.statusEffects.isEmpty()) return;
        for (StatusEffect se : new ArrayList<>(sc.statusEffects)) {
            try {
                var eff = se.getOnEndOfTurnEffect();
                if (eff != null) eff.apply(e, new UnitTarget(e), gameState);
            } catch (Exception ex) {
                LOGGER.warning("Error applying end of turn effect: " + ex.getMessage());
            }
        }
    }

    private static void applyOnTickSafe(StatusEffect se, Entity e, GameState gameState) {
        try {
            var eff = se.getOnTickEffect();
            if (eff != null) eff.apply(e, new UnitTarget(e), gameState);
        } catch (Exception ex) {
            LOGGER.warning("Error applying on-tick effect: " + ex.getMessage());
        }
    }

    private static void applyOnExpireSafe(StatusEffect se, Entity e, GameState gameState) {
        try {
            var eff = se.getOnExpireEffect();
            if (eff != null) eff.apply(e, new UnitTarget(e), gameState);
        } catch (Exception ex) {
            LOGGER.warning("Error applying on-expire effect: " + ex.getMessage());
        }
    }

    private static void removeStatusSafe(StatusComponent sc, StatusEffect se) {
        try {
            sc.statusEffects.remove(se);
        } catch (Exception ex) {
            LOGGER.warning("Error removing status effect: " + ex.getMessage());
        }
    }
}
