package com.keystone.tactics.systems;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.keystone.tactics.components.HealthKitComponent;
import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.factories.HealthKitFactory;
import com.keystone.tactics.models.GameState;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * System that manages health kit spawning on enemy death and pickup by players.
 */
public class HealthKitSystem extends EntitySystem {
    private static final float DROP_CHANCE = 0.20f;
    private static final int HEAL_AMOUNT = 5;

    private final GameState gameState;
    private final Random random;

    public HealthKitSystem(GameState gameState) {
        this.gameState = gameState;
        this.random = new Random();
    }

    /**
     * Attempt to spawn a health kit at the given position.
     * Called when an enemy dies.
     *
     * @param x Grid X position
     * @param y Grid Y position
     */
    public void trySpawnHealthKit(int x, int y) {
        if (gameState == null || gameState.getEngine() == null) {
            return;
        }

        if (random.nextFloat() < DROP_CHANCE) {
            HealthKitFactory.createHealthKit(gameState.getEngine(), x, y, HEAL_AMOUNT);
        }
    }

    /**
     * Check for health kit pickup when a player unit moves to a position.
     * Called by MovementSystem after a successful move.
     *
     * @param playerUnit The player unit that moved
     * @param x Grid X position
     * @param y Grid Y position
     */
    public void checkPickup(Entity playerUnit, int x, int y) {
        if (playerUnit == null || gameState == null || gameState.getEngine() == null) {
            return;
        }

        Entity healthKit = findHealthKitAt(x, y);
        if (healthKit == null) {
            return;
        }

        var stats = playerUnit.getComponent(com.keystone.tactics.components.StatsComponent.class);
        var hkc = healthKit.getComponent(HealthKitComponent.class);

        if (stats != null && hkc != null) {
            int oldHp = stats.hp;
            stats.hp = Math.min(stats.hp + hkc.healAmount, stats.maxHP);
            int actualHealing = stats.hp - oldHp;

            if (actualHealing > 0 && gameState.getEffectRenderer() != null) {
                    gameState.getEffectRenderer().addScorePopup(x, y, actualHealing, "+HP");
                }

        }

        gameState.getEngine().removeEntity(healthKit);
    }

    /**
     * Find a health kit entity at the given position.
     *
     * @param x Grid X position
     * @param y Grid Y position
     * @return Health kit entity if found, null otherwise
     */
    private Entity findHealthKitAt(int x, int y) {
        if (gameState == null || gameState.getEngine() == null) {
            return null;
        }

        var healthKits = gameState.getEngine().getEntitiesFor(
            com.badlogic.ashley.core.Family.all(HealthKitComponent.class, PositionComponent.class).get()
        );

        for (Entity entity : healthKits) {
            PositionComponent pc = entity.getComponent(PositionComponent.class);
            if (pc != null && pc.x == x && pc.y == y) {
                return entity;
            }
        }

        return null;
    }

    /**
     * Clean up all health kit entities.
     * Should be called when resetting the game or transitioning screens.
     */
    public void cleanup() {
        if (gameState == null || gameState.getEngine() == null) {
            return;
        }

        var healthKits = gameState.getEngine().getEntitiesFor(
            com.badlogic.ashley.core.Family.all(HealthKitComponent.class).get()
        );

        List<Entity> toRemove = new ArrayList<>();
        for (Entity entity : healthKits) {
            toRemove.add(entity);
        }

        for (Entity entity : toRemove) {
            gameState.getEngine().removeEntity(entity);
        }
    }
}

