package com.keystone.tactics.systems;

import com.badlogic.ashley.core.*;
import com.badlogic.ashley.utils.ImmutableArray;
import com.keystone.tactics.components.*;
import com.keystone.tactics.interfaces.Ability;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.pathfinding.Pathfinder;
import com.keystone.tactics.utilities.TargetFinderUtils;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Simple AI system for enemy units.
 * Enemies use basic behaviors based on their type.
 */
public class EnemyAISystem extends EntitySystem {
    private static final Logger LOGGER = Logger.getLogger(EnemyAISystem.class.getName());

    private ImmutableArray<Entity> enemies;
    private final GameState gameState;

    public EnemyAISystem(GameState gameState) {
        this.gameState = gameState;
    }

    @Override
    public void addedToEngine(Engine engine) {
        enemies = engine.getEntitiesFor(
            Family.all(
                UnitReferenceComponent.class,
                FactionComponent.class,
                PositionComponent.class,
                StatsComponent.class
            ).get()
        );
    }

    @Override
    public void update(float deltaTime) {
        if (gameState == null || gameState.isPlayerTurn()) {
            return;
        }

        if (enemies == null) return;

        boolean anyEnemyCanAct = false;

        for (Entity enemy : enemies) {
            if (enemy == null) continue;

            FactionComponent fc = enemy.getComponent(FactionComponent.class);
            if (fc == null || fc.faction != FactionComponent.Faction.ENEMY) {
                continue;
            }

            StatsComponent stats = enemy.getComponent(StatsComponent.class);
            if (stats != null && stats.hp > 0 && stats.currentAP > 0 && !stats.hasAttacked) {
                anyEnemyCanAct = true;
            }

            processEnemyTurn(enemy);
        }

        if (!anyEnemyCanAct) {
            LOGGER.info("All enemies have exhausted their actions - automatically ending enemy turn");
            if (gameState.getTurnManager() != null) {
                gameState.getTurnManager().endTurn();
            }
        }
    }

    private void processEnemyTurn(Entity enemy) {
        StatsComponent stats = enemy.getComponent(StatsComponent.class);

        if (stats == null || stats.hp <= 0) {
            return;
        }

        if (stats.currentAP <= 0 || stats.hasAttacked) {
            return;
        }

        if (LOGGER.isLoggable(java.util.logging.Level.FINE)) {
            LOGGER.fine(String.format("Enemy %s acting with AP=%d", enemy, stats.currentAP));
        }

        if (tryUseAbility(enemy)) {
            return;
        }

        moveTowardPlayer(enemy);
    }

    private boolean tryUseAbility(Entity enemy) {
        AbilityComponent ac = enemy.getComponent(AbilityComponent.class);
        if (ac == null || ac.abilities == null || ac.abilities.isEmpty()) {
            return false;
        }

        Ability ability = ac.abilities.getFirst();
        if (ability == null || !ability.canUse(enemy, gameState)) {
            return false;
        }

        List<Target> targets = ability.getValidTargets(enemy, gameState);
        if (targets == null || targets.isEmpty()) {
            return false;
        }

        Target nearestTarget = findNearestTarget(enemy, targets);
        if (nearestTarget == null) {
            nearestTarget = targets.getFirst();
        }

        enemy.add(new AbilityIntentComponent(ability, nearestTarget));

        if (LOGGER.isLoggable(Level.FINE)) {
            LOGGER.fine("Enemy using ability: " + ability.name() + " on nearest target");
        }

        return true;
    }

    /**
     * Find the nearest target from a list of valid targets.
     * Uses Manhattan distance from the enemy's position.
     */
    private Target findNearestTarget(Entity enemy, List<Target> targets) {
        PositionComponent enemyPos = enemy.getComponent(PositionComponent.class);
        if (enemyPos == null || targets == null || targets.isEmpty()) {
            return null;
        }

        Target nearest = null;
        int minDistance = Integer.MAX_VALUE;

        for (Target target : targets) {
            Integer[] targetPos = getTargetPosition(target);

            int distance = TargetFinderUtils.manhattanDistance(enemy, targetPos[0], targetPos[1]);
            if (distance >= 0 && distance < minDistance) {
                minDistance = distance;
                nearest = target;
            }
        }

        return nearest;
    }

    /**
     * Extract position from a target.
     * Returns [x, y] or null if position cannot be determined.
     */
    private Integer[] getTargetPosition(Target target) {
        if (target == null) return new Integer[0];

        Integer x = target.getX();
        Integer y = target.getY();

        if (x != null && y != null) {
            return new Integer[]{x, y};
        }

        return new Integer[0];
    }

    private void moveTowardPlayer(Entity enemy) {
        PositionComponent enemyPos = enemy.getComponent(PositionComponent.class);
        if (enemyPos == null) return;

        Entity nearestPlayer = findNearestPlayer(enemyPos.x, enemyPos.y);
        if (nearestPlayer == null) return;

        PositionComponent playerPos = nearestPlayer.getComponent(PositionComponent.class);
        if (playerPos == null) return;

        int[] nextStep = Pathfinder.findNextStep(
            enemyPos.x, enemyPos.y,
            playerPos.x, playerPos.y,
            this::isWalkableForPathfinding
        );

        if (nextStep != null) {
            int targetX = nextStep[0];
            int targetY = nextStep[1];

            if (isValidMove(targetX, targetY)) {
                enemy.add(new MovementIntentComponent(targetX, targetY));

                if (LOGGER.isLoggable(Level.FINE)) {
                    LOGGER.fine(String.format("Enemy pathfinding from (%d,%d) to (%d,%d)",
                        enemyPos.x, enemyPos.y, targetX, targetY));
                }
            }
        } else {
            if (LOGGER.isLoggable(Level.FINE)) {
                LOGGER.fine(String.format("Enemy at (%d,%d) cannot find path to player",
                    enemyPos.x, enemyPos.y));
            }
        }
    }

    /**
     * Check if a tile is walkable for pathfinding purposes.
     * Used by A* algorithm to determine valid paths.
     */
    private boolean isWalkableForPathfinding(int x, int y) {
        if (gameState == null || gameState.getEngine() == null) return false;

        GridSystem gridSystem = gameState.getEngine().getSystem(GridSystem.class);
        if (gridSystem == null) return false;

        Entity tileEntity = gridSystem.getTileEntity(x, y);
        if (tileEntity == null) return false;

        TileComponent tileComp = tileEntity.getComponent(TileComponent.class);
        return tileComp != null && tileComp.walkable;
    }

    private Entity findNearestPlayer(int x, int y) {
        if (gameState == null) return null;

        var players = gameState.getUnitsByFaction(FactionComponent.Faction.PLAYER);
        if (players.isEmpty()) return null;

        Entity tempEntity = new Entity();
        PositionComponent tempPos = new PositionComponent();
        tempPos.x = x;
        tempPos.y = y;
        tempEntity.add(tempPos);

        return TargetFinderUtils.findNearest(tempEntity, players).orElse(null);
    }

    private boolean isValidMove(int x, int y) {
        if (gameState == null || gameState.getEngine() == null) return false;

        GridSystem gridSystem = gameState.getEngine().getSystem(GridSystem.class);
        if (gridSystem == null) return false;

        Entity tileEntity = gridSystem.getTileEntity(x, y);
        if (tileEntity == null) return false;

        var tileComp = tileEntity.getComponent(TileComponent.class);
        if (tileComp == null || !tileComp.walkable) return false;

        Entity occupant = gridSystem.getOccupantEntity(x, y);
        return occupant == null;
    }
}

