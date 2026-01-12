package com.keystone.tactics.effects;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.components.MovementIntentComponent;
import com.keystone.tactics.components.StatsComponent;
import com.keystone.tactics.components.TileComponent;
import com.keystone.tactics.interfaces.Effect;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.models.KillType;
import com.keystone.tactics.systems.GridSystem;
import com.keystone.tactics.systems.ScoringSystem;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Knockback effect that pushes a target away from the user.
 * Pushes the target in a straight line for a specified distance.
 * Handles collisions with walls and other entities.
 */
public class KnockbackEffect implements Effect {
    private static final Logger LOGGER = Logger.getLogger(KnockbackEffect.class.getName());

    private final int distance;
    private final boolean endsTurn;
    private static final int WALL_COLLISION_DAMAGE = 2;
    private static final int ENTITY_COLLISION_DAMAGE = 1;

    public KnockbackEffect(int distance, boolean endsTurn) {
        this.distance = distance;
        this.endsTurn = endsTurn;
    }

    @Override
    public void apply(Entity userEntity, Target target, GameState state) {
        if (userEntity == null || target == null || state == null) return;

        Entity targetEntity = target.entity();
        if (targetEntity == null) return;

        PositionComponent userPos = userEntity.getComponent(PositionComponent.class);
        PositionComponent targetPos = targetEntity.getComponent(PositionComponent.class);

        if (userPos == null || targetPos == null) return;

        int dx = targetPos.x - userPos.x;
        int dy = targetPos.y - userPos.y;

        int dirX = Integer.compare(dx, 0);
        int dirY = Integer.compare(dy, 0);

        int knockbackX = targetPos.x;
        int knockbackY = targetPos.y;
        boolean hitWall = false;
        Entity collidedEntity = null;

        for (int i = 0; i < distance; i++) {
            int nextX = knockbackX + dirX;
            int nextY = knockbackY + dirY;

            CollisionResult collision = checkKnockbackCollision(nextX, nextY, targetEntity, state);

            if (collision.type == CollisionType.WALL || collision.type == CollisionType.BLOCKED) {
                hitWall = true;
                break;
            } else if (collision.type == CollisionType.ENTITY) {
                collidedEntity = collision.entity;
                break;
            }

            knockbackX = nextX;
            knockbackY = nextY;
        }

        if (hitWall) {
            applyWallCollisionDamage(userEntity, targetEntity, state);
        }

        if (collidedEntity != null) {
            applyEntityCollisionDamage(userEntity, targetEntity, collidedEntity, state);
        }

        if ((knockbackX != targetPos.x || knockbackY != targetPos.y) && state.getEffectRenderer() != null) {
                state.getEffectRenderer().addKnockbackIndicator(
                    targetPos.x, targetPos.y, knockbackX, knockbackY
                );
            }


        if (knockbackX != targetPos.x || knockbackY != targetPos.y) {
            targetEntity.add(new MovementIntentComponent(knockbackX, knockbackY, true));
        } else if ((hitWall || collidedEntity != null) && LOGGER.isLoggable(Level.FINE)) {
                LOGGER.fine(String.format("Knockback blocked at (%d,%d) - %s",
                    targetPos.x, targetPos.y,
                    hitWall ? "WALL COLLISION" : "ENTITY COLLISION"));
            }


        if (endsTurn) {
            EndTurnHelper.endTurnForUser(userEntity);
        }
    }

    private enum CollisionType {
        NONE,
        WALL,
        ENTITY,
        BLOCKED
    }

    private static class CollisionResult {
        CollisionType type;
        Entity entity;

        CollisionResult(CollisionType type) {
            this.type = type;
            this.entity = null;
        }

        CollisionResult(CollisionType type, Entity entity) {
            this.type = type;
            this.entity = entity;
        }
    }

    private CollisionResult checkKnockbackCollision(int x, int y, Entity movingEntity, GameState state) {
        if (state == null || state.getEngine() == null) {
            return new CollisionResult(CollisionType.BLOCKED);
        }

        GridSystem gridSystem = state.getEngine().getSystem(GridSystem.class);
        if (gridSystem == null) {
            return new CollisionResult(CollisionType.BLOCKED);
        }

        Entity tileEntity = gridSystem.getTileEntity(x, y);
        if (tileEntity == null) {
            return new CollisionResult(CollisionType.WALL);
        }

        TileComponent tileComp = tileEntity.getComponent(TileComponent.class);
        if (tileComp == null || !tileComp.walkable) {
            return new CollisionResult(CollisionType.WALL);
        }

        Entity occupant = gridSystem.getOccupantEntity(x, y);
        if (occupant != null && occupant != movingEntity) {
            return new CollisionResult(CollisionType.ENTITY, occupant);
        }

        return new CollisionResult(CollisionType.NONE);
    }

    private void applyWallCollisionDamage(Entity userEntity, Entity entity, GameState state) {
        if (entity == null) return;

        StatsComponent stats = entity.getComponent(StatsComponent.class);
        if (stats != null) {
            int oldHp = stats.hp;
            stats.hp = Math.max(0, stats.hp - WALL_COLLISION_DAMAGE);

            if (stats.hp == 0 && state != null && state.getEngine() != null) {
                if (oldHp > 0) {
                    FactionComponent userFaction = userEntity != null ? userEntity.getComponent(FactionComponent.class) : null;
                    FactionComponent targetFaction = entity.getComponent(FactionComponent.class);

                    boolean isPlayerKilledEnemy = (userFaction != null && userFaction.faction == FactionComponent.Faction.PLAYER) &&
                                                   (targetFaction != null && targetFaction.faction == FactionComponent.Faction.ENEMY);

                    if (isPlayerKilledEnemy) {
                        ScoringSystem scoringSystem = state.getEngine().getSystem(ScoringSystem.class);
                        if (scoringSystem != null) {
                            int points = scoringSystem.registerKill(KillType.KNOCKBACK);

                            if (state.getEffectRenderer() != null) {
                                PositionComponent pc = entity.getComponent(PositionComponent.class);
                                if (pc != null) {
                                    state.getEffectRenderer().addScorePopup(
                                        pc.x, pc.y, points, "Knockback"
                                    );

                                    int comboCount = scoringSystem.getCurrentCombo();
                                    if (comboCount >= ScoringSystem.COMBO_THRESHOLD) {
                                        int multiplier = scoringSystem.getComboMultiplier();
                                        state.getEffectRenderer().addComboPopup(
                                            pc.x, pc.y, comboCount, multiplier
                                        );
                                    }
                                }
                            }
                        }
                    }
                }

                GridSystem gridSystem = state.getEngine().getSystem(GridSystem.class);
                PositionComponent pc = entity.getComponent(PositionComponent.class);
                if (gridSystem != null && pc != null) {
                    gridSystem.setOccupant(pc.x, pc.y, null);
                }

                FactionComponent fc = entity.getComponent(FactionComponent.class);
                if (fc != null && fc.faction == FactionComponent.Faction.ENEMY && pc != null) {
                    com.keystone.tactics.systems.HealthKitSystem healthKitSystem =
                        state.getEngine().getSystem(com.keystone.tactics.systems.HealthKitSystem.class);
                    if (healthKitSystem != null) {
                        healthKitSystem.trySpawnHealthKit(pc.x, pc.y);
                    }
                }

                state.getEngine().removeEntity(entity);
            }
        }
    }

    private void applyEntityCollisionDamage(Entity userEntity, Entity entity1, Entity entity2, GameState state) {
        if (entity1 == null || entity2 == null) return;

        damageEntity(userEntity, entity1, state);
        damageEntity(userEntity, entity2, state);
    }

    private void damageEntity(Entity userEntity, Entity entity, GameState state) {
        StatsComponent stats = entity.getComponent(StatsComponent.class);
        if (stats != null) {
            int oldHp = stats.hp;
            stats.hp = Math.max(0, stats.hp - KnockbackEffect.ENTITY_COLLISION_DAMAGE);

            if (stats.hp == 0 && state != null && state.getEngine() != null) {
                if (oldHp > 0) {
                    FactionComponent userFaction = userEntity != null ? userEntity.getComponent(FactionComponent.class) : null;
                    FactionComponent targetFaction = entity.getComponent(FactionComponent.class);

                    boolean isPlayerKilledEnemy = (userFaction != null && userFaction.faction == FactionComponent.Faction.PLAYER) &&
                                                   (targetFaction != null && targetFaction.faction == FactionComponent.Faction.ENEMY);

                    if (isPlayerKilledEnemy) {
                        ScoringSystem scoringSystem = state.getEngine().getSystem(ScoringSystem.class);
                        if (scoringSystem != null) {
                            int points = scoringSystem.registerKill(KillType.COLLISION);

                            if (state.getEffectRenderer() != null) {
                                PositionComponent pc = entity.getComponent(PositionComponent.class);
                                if (pc != null) {
                                    state.getEffectRenderer().addScorePopup(
                                        pc.x, pc.y, points, "Collision"
                                    );

                                    int comboCount = scoringSystem.getCurrentCombo();
                                    if (comboCount >= ScoringSystem.COMBO_THRESHOLD) {
                                        int multiplier = scoringSystem.getComboMultiplier();
                                        state.getEffectRenderer().addComboPopup(
                                            pc.x, pc.y, comboCount, multiplier
                                        );
                                    }
                                }
                            }
                        }
                    }
                }

                GridSystem gridSystem = state.getEngine().getSystem(GridSystem.class);
                PositionComponent pc = entity.getComponent(PositionComponent.class);
                if (gridSystem != null && pc != null) {
                    gridSystem.setOccupant(pc.x, pc.y, null);
                }

                FactionComponent fc = entity.getComponent(FactionComponent.class);
                if (fc != null && fc.faction == FactionComponent.Faction.ENEMY && pc != null) {
                    com.keystone.tactics.systems.HealthKitSystem healthKitSystem =
                        state.getEngine().getSystem(com.keystone.tactics.systems.HealthKitSystem.class);
                    if (healthKitSystem != null) {
                        healthKitSystem.trySpawnHealthKit(pc.x, pc.y);
                    }
                }

                state.getEngine().removeEntity(entity);
            }
        }
    }
}

