package com.keystone.tactics.factories;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.abilities.SimpleAbility;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.TileComponent;
import com.keystone.tactics.effects.CompositeEffect;
import com.keystone.tactics.effects.DamageEffect;
import com.keystone.tactics.effects.KnockbackEffect;
import com.keystone.tactics.enemies.EnemyType;
import com.keystone.tactics.interfaces.Ability;
import com.keystone.tactics.systems.GridSystem;
import com.keystone.tactics.targeting.SingleEnemyTargetingRule;
import com.keystone.tactics.targeting.UnitRangeTargetingRule;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Factory for spawning enemy entities with type-specific stats and abilities.
 */
public class EnemyFactory {

    private EnemyFactory() {}

    /**
     * Create an enemy entity of the specified type.
     *
     * @param engine The Ashley ECS engine
     * @param x Grid X position
     * @param y Grid Y position
     * @param type Enemy type (determines stats, color, abilities)
     * @return Created enemy entity
     */
    public static Entity createEnemy(Engine engine, int x, int y, EnemyType type) {
        if (engine == null || type == null) return null;

        List<Ability> abilities = createEnemyAbilities(type);

        Entity enemy = UnitFactory.createUnit(
            engine,
            x, y,
            type.getBaseHP(),
            type.getBaseAP(),
            FactionComponent.Faction.ENEMY,
            abilities,
            type.getColor(),
            type.getRole()
        );

        if (enemy != null) {
            enemy.add(new com.keystone.tactics.components.EnemyTypeComponent(type));
        }

        return enemy;
    }

    /**
     * Create abilities for enemy type.
     */
    private static List<Ability> createEnemyAbilities(EnemyType type) {
        List<Ability> abilities = new ArrayList<>();

        switch (type) {
            case GRUNT:
                abilities.add(new SimpleAbility(
                    "Bite",
                    1,
                    new UnitRangeTargetingRule(1, false, true, false),
                    new DamageEffect(2, true)
                ));
                break;

            case CHARGER:
                abilities.add(new SimpleAbility(
                    "Ram",
                    1,
                    new UnitRangeTargetingRule(1, false, true, false),
                    new CompositeEffect(
                        new DamageEffect(3, false),
                        new KnockbackEffect(1, true)
                    )
                ));
                break;

            case BOMBER:
                abilities.add(new SimpleAbility(
                    "Scratch",
                    1,
                    new SingleEnemyTargetingRule(),
                    new DamageEffect(1, true)
                ));
                break;

            case BRUISER:
                abilities.add(new SimpleAbility(
                    "Smash",
                    1,
                    new SingleEnemyTargetingRule(),
                    new DamageEffect(4, true)
                ));
                break;

            case ELITE:
                abilities.add(new SimpleAbility(
                    "Strike",
                    1,
                    new SingleEnemyTargetingRule(),
                    new DamageEffect(3, false)
                ));
                break;
        }

        return abilities;
    }

    /**
     * Spawn a wave of enemies at the top of the grid.
     * Validates spawn positions to ensure no overlap with existing units.
     *
     * @param engine The Ashley ECS engine
     * @param waveNumber Current wave number (affects composition)
     * @return List of spawned enemies
     */
    public static List<Entity> spawnWave(Engine engine, int waveNumber) {
        List<Entity> enemies = new ArrayList<>();
        GridSystem gridSystem = engine.getSystem(GridSystem.class);

        switch (waveNumber) {
            case 1 -> {
                enemies.add(createEnemyAtValidPosition(engine, gridSystem, 2, EnemyType.GRUNT));
                enemies.add(createEnemyAtValidPosition(engine, gridSystem, 4, EnemyType.GRUNT));
                enemies.add(createEnemyAtValidPosition(engine, gridSystem, 6, EnemyType.GRUNT));
            }
            case 2 -> {
                enemies.add(createEnemyAtValidPosition(engine, gridSystem, 1, EnemyType.GRUNT));
                enemies.add(createEnemyAtValidPosition(engine, gridSystem, 4, EnemyType.CHARGER));
                enemies.add(createEnemyAtValidPosition(engine, gridSystem, 7, EnemyType.GRUNT));
            }
            case 3 -> {
                enemies.add(createEnemyAtValidPosition(engine, gridSystem, 2, EnemyType.GRUNT));
                enemies.add(createEnemyAtValidPosition(engine, gridSystem, 4, EnemyType.BOMBER));
                enemies.add(createEnemyAtValidPosition(engine, gridSystem, 6, EnemyType.GRUNT));
            }
            default -> {
                int numEnemies = Math.min(3 + waveNumber / 2, 5);
                for (int i = 0; i < numEnemies; i++) {
                    int x = 1 + i * (6 / numEnemies);
                    EnemyType type = getRandomEnemyType(waveNumber);
                    enemies.add(createEnemyAtValidPosition(engine, gridSystem, x, type));
                }
            }
        }

        enemies.removeIf(Objects::isNull);

        return enemies;
    }

    /**
     * Create an enemy at a valid position, checking for occupancy and finding alternatives if needed.
     *
     * @param engine     The Ashley ECS engine
     * @param gridSystem GridSystem for occupancy checks
     * @param preferredX Preferred X position
     * @param type       Enemy type to spawn
     * @return Created enemy entity, or null if no valid position found
     */
    private static Entity createEnemyAtValidPosition(Engine engine, GridSystem gridSystem,
                                                     int preferredX, EnemyType type) {
        if (isPositionValid(gridSystem, preferredX, 6)) {
            return createEnemy(engine, preferredX, 6, type);
        }

        int[] xOffsets = {-1, 1, -2, 2, -3, 3, -4, 4};

        for (int offset : xOffsets) {
            int newX = preferredX + offset;
            if (isPositionValid(gridSystem, newX, 6)) {
                return createEnemy(engine, newX, 6, type);
            }
        }

        int alternateY = 7;
        if (isPositionValid(gridSystem, preferredX, alternateY)) {
            return createEnemy(engine, preferredX, alternateY, type);
        }

        for (int offset : xOffsets) {
            int newX = preferredX + offset;
            if (isPositionValid(gridSystem, newX, alternateY)) {
                return createEnemy(engine, newX, alternateY, type);
            }
        }
        return null;
    }

    /**
     * Check if a position is valid for spawning (in bounds, walkable, not occupied).
     */
    private static boolean isPositionValid(GridSystem gridSystem, int x, int y) {
        if (gridSystem == null) return false;

        if (x < 0 || x >= 8 || y < 0 || y >= 8) return false;

        Entity tile = gridSystem.getTileEntity(x, y);
        if (tile == null) return false;

        TileComponent tc = tile.getComponent(TileComponent.class);
        if (tc == null || !tc.isWalkable()) return false;

        Entity occupant = gridSystem.getOccupantEntity(x, y);
        return occupant == null;
    }

    /**
     * Get a random enemy type based on wave number.
     * Later waves have stronger enemies.
     */
    private static EnemyType getRandomEnemyType(int waveNumber) {
        if (waveNumber < 3) {
            return EnemyType.GRUNT;
        } else if (waveNumber < 5) {
            return Math.random() < 0.5 ? EnemyType.GRUNT : EnemyType.CHARGER;
        } else if (waveNumber < 7) {
            double roll = Math.random();
            if (roll < 0.3) return EnemyType.BOMBER;
            else if (roll < 0.6) return EnemyType.CHARGER;
            else return EnemyType.GRUNT;
        } else if (waveNumber < 10) {
            double roll = Math.random();
            if (roll < 0.2) return EnemyType.BRUISER;
            else if (roll < 0.4) return EnemyType.BOMBER;
            else if (roll < 0.7) return EnemyType.CHARGER;
            else return EnemyType.GRUNT;
        } else {
            double roll = Math.random();
            if (roll < 0.1) return EnemyType.ELITE;
            else if (roll < 0.25) return EnemyType.BRUISER;
            else if (roll < 0.45) return EnemyType.BOMBER;
            else if (roll < 0.7) return EnemyType.CHARGER;
            else return EnemyType.GRUNT;
        }
    }
}

