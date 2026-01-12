package com.keystone.tactics.systems;

import com.badlogic.ashley.core.*;
import com.badlogic.ashley.utils.ImmutableArray;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.keystone.tactics.components.*;
import com.keystone.tactics.models.GameState;

import static com.keystone.tactics.components.FactionComponent.Faction.PLAYER;
import static com.keystone.tactics.effects.StatusEffectType.SLOW;

/**
 * MovementSystem consumes MovementIntentComponent on entities and performs the move.
 * It checks occupancy and walkability by consulting GridSystem (if present) or scanning PositionComponents,
 * then updates the PositionComponent and the tile OccupancyComponent so ECS is authoritative.
 * This system avoids mutating the domain `Unit` and does not rely on domain syncing.
 */
public class MovementSystem extends EntitySystem {
    private ImmutableArray<Entity> entities;
    private static final Logger LOGGER = Logger.getLogger(MovementSystem.class.getName());
    private final ComponentMapper<MovementIntentComponent> mm = ComponentMapper.getFor(MovementIntentComponent.class);
    private final ComponentMapper<PositionComponent> pm = ComponentMapper.getFor(PositionComponent.class);
    private final ComponentMapper<UnitReferenceComponent> rm = ComponentMapper.getFor(UnitReferenceComponent.class);
    private final ComponentMapper<StatsComponent> sm = ComponentMapper.getFor(StatsComponent.class);
    private final GameState gameState;

    public MovementSystem(GameState gameState) { this.gameState = gameState; }

    @Override
    public void addedToEngine(Engine engine) {
        entities = engine.getEntitiesFor(Family.all(MovementIntentComponent.class, PositionComponent.class, UnitReferenceComponent.class).get());
    }

    @Override
    public void update(float deltaTime) {
        Engine engine = getEngine();
        if (engine == null) return;

        for (Entity e : entities) {
            processEntityMovement(e);
        }
    }

    private int availableAPFor(StatsComponent sc) {
        return sc != null ? sc.currentAP : -1;
    }

    private void processEntityMovement(Entity e) {
        MovementIntentComponent mi = mm.get(e);
        PositionComponent pc = pm.get(e);
        UnitReferenceComponent rc = rm.get(e);
        if (mi == null || pc == null || rc == null) return;

        StatsComponent sc = sm.get(e);

        if (!mi.forced) {
            if (sc != null && sc.hasAttacked) {
                if (LOGGER.isLoggable(Level.FINE)) {
                    LOGGER.fine(String.format("MovementSystem: entity=%s has already acted, blocking movement", e));
                }
                e.remove(MovementIntentComponent.class);
                return;
            }

            int availableAP = availableAPFor(sc);
            if (LOGGER.isLoggable(Level.FINE)) LOGGER.fine(String.format("MovementSystem: entity=%s ecsAP=%d availableAP=%d target=(%d,%d)", e, sc != null ? sc.currentAP : -1, availableAP, mi.targetX, mi.targetY));
            if (availableAP <= 0) {
                handleNoAP(availableAP, mi, e);
                return;
            }
        } else {
            if (LOGGER.isLoggable(Level.FINE)) {
                LOGGER.fine(String.format("MovementSystem: FORCED movement for entity=%s target=(%d,%d)",
                    e, mi.targetX, mi.targetY));
            }
        }

        GridSystem gs = getEngine().getSystem(GridSystem.class);
        if (gs != null) {
            Entity tileEnt = gs.getTileEntity(mi.targetX, mi.targetY);
            if (tileEnt == null) {
                handleBlocked(mi);
                e.remove(MovementIntentComponent.class);
                return;
            }
            TileComponent tc = tileEnt.getComponent(TileComponent.class);
            if (tc != null && !tc.walkable) {
                handleBlocked(mi);
                e.remove(MovementIntentComponent.class);
                return;
            }
        }

        boolean occupied = isOccupied(getEngine(), mi.targetX, mi.targetY, e);
        if (LOGGER.isLoggable(Level.FINE)) LOGGER.fine(String.format("MovementSystem: occupancy check for target=(%d,%d) result=%b", mi.targetX, mi.targetY, occupied));
        if (occupied) {
            handleOccupied(mi);
            e.remove(MovementIntentComponent.class);
            return;
        }

        applyMove(sc, pc, mi, e);
        e.remove(MovementIntentComponent.class);
    }

    private void handleNoAP(int availableAP, MovementIntentComponent mi, Entity e) {
        if (LOGGER.isLoggable(Level.FINE)) {
            String msg = String.format("Skipping move for entity=%s availableAP=%d target=(%d,%d)", e, availableAP, mi.targetX, mi.targetY);
            LOGGER.fine(msg);
        }
    }

    private void handleOccupied(MovementIntentComponent mi) {
        if (LOGGER.isLoggable(Level.FINE)) {
            String msg = String.format("Target occupied for unit move target=(%d,%d) skipping", mi.targetX, mi.targetY);
            LOGGER.fine(msg);
        }
    }

    private void handleBlocked(MovementIntentComponent mi) {
        if (LOGGER.isLoggable(Level.FINE)) {
            String msg = String.format("Target blocked (not walkable or out of bounds) for target=(%d,%d) skipping", mi.targetX, mi.targetY);
            LOGGER.fine(msg);
        }
    }

    private void applyMove(StatsComponent sc, PositionComponent pc, MovementIntentComponent mi, Entity mover) {
        int oldX = pc.x;
        int oldY = pc.y;

        // Calculate Manhattan distance
        int requestedDistance = Math.abs(mi.targetX - oldX) + Math.abs(mi.targetY - oldY);

        int finalTargetX = mi.targetX;
        int finalTargetY = mi.targetY;
        int actualDistance = requestedDistance;
        int apCost = 0;

        if (!mi.forced) {
            int movementBonus = 0;
            UpgradeComponent upgradeComp =
                mover.getComponent(UpgradeComponent.class);
            if (upgradeComp != null && upgradeComp.tacticalBootsMovementBonus > 0) {
                movementBonus = upgradeComp.tacticalBootsMovementBonus;
                upgradeComp.tacticalBootsMovementBonus = 0; // Consume bonus
                if (LOGGER.isLoggable(Level.FINE)) {
                    LOGGER.fine("Tactical Boots: +"+movementBonus+" movement range");
                }
            }

            int maxAllowedDistance = getMaxMovementDistance(mover, requestedDistance + movementBonus);

            actualDistance = Math.min(requestedDistance, maxAllowedDistance);

            if (actualDistance <= 0) {
                if (LOGGER.isLoggable(Level.FINE)) {
                    LOGGER.fine("Entity slowed to 0 movement - cannot move");
                }
                return;
            }

            if (actualDistance < requestedDistance) {
                int dx = mi.targetX - oldX;
                int dy = mi.targetY - oldY;

                if (Math.abs(dx) + Math.abs(dy) > 0) {
                    double ratio = (double) actualDistance / requestedDistance;
                    int cappedDx = (int) Math.round(dx * ratio);
                    int cappedDy = (int) Math.round(dy * ratio);

                    finalTargetX = oldX + cappedDx;
                    finalTargetY = oldY + cappedDy;

                    if (LOGGER.isLoggable(Level.FINE)) {
                        LOGGER.fine(String.format("Movement reduced by SLOW: requested=%d, allowed=%d, actual=%d",
                            requestedDistance, maxAllowedDistance, actualDistance));
                    }
                }
            }

            apCost = (actualDistance + 1) / 2;
        } else {
            if (LOGGER.isLoggable(Level.FINE)) {
                LOGGER.fine(String.format("FORCED movement: distance=%d, no AP cost", requestedDistance));
            }
        }

        GridSystem gs = getEngine().getSystem(GridSystem.class);
        if (gs != null) {
            try { gs.setOccupant(oldX, oldY, null); } catch (Exception _) { /* ignore occupant update failures */ }
        }

        pc.x = finalTargetX;
        pc.y = finalTargetY;

        if (!mi.forced && sc != null) {
            sc.currentAP = Math.max(0, sc.currentAP - apCost);
        }

        if (gs != null) {
            try { gs.setOccupant(finalTargetX, finalTargetY, mover); } catch (Exception _) { /* ignore occupant update failures */ }
        }

        if (LOGGER.isLoggable(Level.FINE)) {
            if (mi.forced) {
                LOGGER.fine(String.format("Forced move entity to (%d,%d) distance=%d",
                    finalTargetX, finalTargetY, actualDistance));
            } else {
                LOGGER.fine(String.format("Moved entity to (%d,%d) distance=%d apCost=%d newAP=%d",
                    finalTargetX, finalTargetY, actualDistance, apCost, sc != null ? sc.currentAP : -1));
            }
        }

        FactionComponent fc = mover.getComponent(FactionComponent.class);
        if (fc != null && fc.faction == PLAYER && gameState != null && gameState.getEngine() != null) {
                HealthKitSystem healthKitSystem =
                    gameState.getEngine().getSystem(HealthKitSystem.class);
                if (healthKitSystem != null) {
                    healthKitSystem.checkPickup(mover, finalTargetX, finalTargetY);
                }
            }

    }

    /**
     * Calculate maximum movement distance considering SLOW status effects.
     * Each SLOW effect reduces movement by its magnitude (in tiles).
     */
    private int getMaxMovementDistance(Entity entity, int baseDistance) {
        if (entity == null) return baseDistance;

        StatusComponent statusComp =
            entity.getComponent(StatusComponent.class);

        if (statusComp == null || statusComp.statusEffects.isEmpty()) {
            return baseDistance;
        }

        int totalSlowPenalty = 0;
        for (com.keystone.tactics.models.StatusEffect status : statusComp.statusEffects) {
            if (status.getType() == SLOW) {
                totalSlowPenalty += status.getMagnitude();
            }
        }

        return Math.max(0, baseDistance - totalSlowPenalty);
    }

    private boolean isOccupied(Engine engine, int tx, int ty, Entity self) {
        GridSystem gs = engine != null ? engine.getSystem(GridSystem.class) : null;
        if (gs != null) {
            try {
                Entity occupant = gs.getOccupantEntity(tx, ty);
                return occupant != null && occupant != self;
            } catch (Exception _) { /* ignore grid lookup errors and fall back */ }
        }

        if (engine == null) return false;
        ImmutableArray<Entity> all = engine.getEntitiesFor(Family.all(PositionComponent.class).get());
        for (Entity other : all) {
            if (other == self) continue;
            PositionComponent opc = other.getComponent(PositionComponent.class);
            if (opc != null && opc.x == tx && opc.y == ty) return true;
        }
        return false;
    }
}
