package com.keystone.tactics.systems;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.HazardComponent;
import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.components.StatsComponent;
import com.keystone.tactics.components.TileComponent;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.models.KillType;

/**
 * System that manages hazards on the battlefield.
 * Handles hazard creation, duration, and damage application.
 */
public class HazardSystem extends EntitySystem {
    private final GameState gameState;
    private ImmutableArray<Entity> hazardTiles;

    public HazardSystem(GameState gameState) {
        this.gameState = gameState;
    }

    @Override
    public void addedToEngine(Engine engine) {
        super.addedToEngine(engine);
        hazardTiles = engine.getEntitiesFor(
            Family.all(TileComponent.class, HazardComponent.class).get()
        );
    }

    /**
     * Create a hazard at the specified position.
     */
    public void createHazard(int x, int y, HazardComponent.HazardType type, int damage, int duration) {
        if (getEngine() == null) return;

        GridSystem gridSystem = getEngine().getSystem(GridSystem.class);
        if (gridSystem == null) return;

        Entity tileEntity = gridSystem.getTileEntity(x, y);
        if (tileEntity == null) return;

        HazardComponent hazard = tileEntity.getComponent(HazardComponent.class);
        if (hazard == null) {
            hazard = new HazardComponent(type, damage, duration, false);
            tileEntity.add(hazard);

            TileComponent tc = tileEntity.getComponent(TileComponent.class);
            if (tc != null) {
                tc.markAsHazard();
            }
        } else {
            hazard.damage += damage;
            hazard.duration = Math.max(hazard.duration, duration);
        }
    }

    /**
     * Remove hazard from a tile.
     */
    public void removeHazard(int x, int y) {
        if (getEngine() == null) return;

        GridSystem gridSystem = getEngine().getSystem(GridSystem.class);
        if (gridSystem == null) return;

        Entity tileEntity = gridSystem.getTileEntity(x, y);
        if (tileEntity == null) return;

        tileEntity.remove(HazardComponent.class);

        // Clear hazard metadata tag
        TileComponent tc = tileEntity.getComponent(TileComponent.class);
        if (tc != null) {
            tc.clearHazard();
        }
    }

    /**
     * Apply hazard damage to units standing on hazardous tiles.
     */
    public void applyHazardDamage() {
        if (hazardTiles == null) return;

        int explosionKills = 0;

        for (Entity hazardTile : hazardTiles) {
            HazardComponent hazard = hazardTile.getComponent(HazardComponent.class);
            PositionComponent pos = hazardTile.getComponent(PositionComponent.class);

            if (hazard == null || pos == null || hazard.damage <= 0) continue;

            GridSystem gridSystem = getEngine().getSystem(GridSystem.class);
            if (gridSystem == null) continue;

            Entity occupant = gridSystem.getOccupantEntity(pos.x, pos.y);
            if (occupant != null) {
                StatsComponent stats = occupant.getComponent(StatsComponent.class);
                if (stats != null) {
                    int oldHp = stats.hp;
                    stats.hp = Math.max(0, stats.hp - hazard.damage);

                    if (stats.hp == 0 && getEngine() != null) {
                        if (oldHp > 0 && hazard.type == HazardComponent.HazardType.EXPLOSION) {
                            FactionComponent targetFaction = occupant.getComponent(FactionComponent.class);
                            boolean isEnemyKilled = (targetFaction != null && targetFaction.faction == FactionComponent.Faction.ENEMY);

                            if (isEnemyKilled) {
                                explosionKills++;

                                ScoringSystem scoringSystem = getEngine().getSystem(ScoringSystem.class);
                                if (scoringSystem != null) {
                                    int points = scoringSystem.registerKill(KillType.EXPLOSION);

                                    GameState gs = getGameStateFromEngine();
                                    if (gs != null && gs.getEffectRenderer() != null) {
                                        gs.getEffectRenderer().addScorePopup(
                                            pos.x, pos.y, points, "Explosion"
                                        );

                                        int comboCount = scoringSystem.getCurrentCombo();
                                        if (comboCount >= ScoringSystem.COMBO_THRESHOLD) {
                                            int multiplier = scoringSystem.getComboMultiplier();
                                            gs.getEffectRenderer().addComboPopup(
                                                pos.x, pos.y, comboCount, multiplier
                                            );
                                        }
                                    }
                                }
                            }
                        }

                        gridSystem.setOccupant(pos.x, pos.y, null);

                        FactionComponent fc = occupant.getComponent(FactionComponent.class);
                        if (fc != null && fc.faction == FactionComponent.Faction.ENEMY) {
                            HealthKitSystem healthKitSystem = getEngine().getSystem(HealthKitSystem.class);
                            if (healthKitSystem != null) {
                                healthKitSystem.trySpawnHealthKit(pos.x, pos.y);
                            }
                        }

                        getEngine().removeEntity(occupant);
                    }
                }
            }
        }

        if (explosionKills >= 2) {
            ScoringSystem scoringSystem = getEngine().getSystem(ScoringSystem.class);
            if (scoringSystem != null) {
                scoringSystem.awardChainReaction(explosionKills);
            }
        }
    }

    /**
     * Tick down hazard durations and remove expired hazards.
     */
    public void tickHazards() {
        if (hazardTiles == null) return;

        for (Entity hazardTile : hazardTiles) {
            HazardComponent hazard = hazardTile.getComponent(HazardComponent.class);
            if (hazard == null) continue;

            if (hazard.duration > 0) {
                hazard.duration--;

                if (hazard.duration == 0) {
                    hazardTile.remove(HazardComponent.class);
                }
            }
        }
    }

    /**
     * Get hazard at position.
     */
    public HazardComponent getHazard(int x, int y) {
        if (getEngine() == null) return null;

        GridSystem gridSystem = getEngine().getSystem(GridSystem.class);
        if (gridSystem == null) return null;

        Entity tileEntity = gridSystem.getTileEntity(x, y);
        if (tileEntity == null) return null;

        return tileEntity.getComponent(HazardComponent.class);
    }

    /**
     * Get GameState reference.
     */
    private GameState getGameStateFromEngine() {
        return gameState;
    }
}

