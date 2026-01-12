package com.keystone.tactics.models;

import java.util.logging.Logger;
import com.badlogic.ashley.core.Entity;

/**
 * TurnManager owns the current turn state and advances turn order. Fully ECS-driven: unit identity is an Entity.
 */
public class TurnManager {
    private static final Logger LOGGER = Logger.getLogger(TurnManager.class.getName());
    public enum Owner { PLAYER, ENEMY, UNIT }
    public enum Phase { START, ACTION, END }

    private final GameState gameState;
    private Owner currentOwner;
    private Entity currentUnit;
    private Phase currentPhase;

    public TurnManager(GameState gameState) {
        this.gameState = gameState;
        Owner ownerFromGameState = Owner.PLAYER;
        if (this.gameState != null) {
            ownerFromGameState = this.gameState.isPlayerTurn() ? Owner.PLAYER : Owner.ENEMY;
        }
        this.currentOwner = ownerFromGameState;
        this.currentUnit = null;
        this.currentPhase = Phase.START;
    }


    public void startPlayerTurn() {
        this.currentOwner = Owner.PLAYER;
        this.currentUnit = null;
        this.currentPhase = Phase.START;
        if (gameState != null) {
            gameState.setPlayerTurn(true);
        }
        onPhaseStart();
    }

    public void startEnemyTurn() {
        this.currentOwner = Owner.ENEMY;
        this.currentUnit = null;
        this.currentPhase = Phase.START;
        if (gameState != null) {
            gameState.setPlayerTurn(false);
        }
        onPhaseStart();
    }

    private void onPhaseStart() {
        if (currentPhase == Phase.START) {
            performStartOfTurnTasks();
            currentPhase = Phase.ACTION;
        }
    }

    private void performStartOfTurnTasks() {
        if (gameState == null) return;

        applyHazardsAndTick();

        switch (currentOwner) {
            case PLAYER -> refreshAPForEntities(gameState.getUnitsByFaction(com.keystone.tactics.components.FactionComponent.Faction.PLAYER));
            case ENEMY -> refreshAPForEntities(gameState.getUnitsByFaction(com.keystone.tactics.components.FactionComponent.Faction.ENEMY));
            case UNIT -> refreshAPForEntities(java.util.List.of(currentUnit));
        }

        syncEcsForCurrentOwner();

        gameState.tickStatuses();

        resetPerTurnUpgradeCounters();

        logApValuesForCurrentOwner();
    }

    private void applyHazardsAndTick() {
        if (gameState == null || gameState.getEngine() == null) return;

        var hazardSystem = gameState.getEngine().getSystem(com.keystone.tactics.systems.HazardSystem.class);
        if (hazardSystem != null) {
            hazardSystem.applyHazardDamage();
            hazardSystem.tickHazards();
        }
    }

    private void syncEcsForCurrentOwner() {
        if (gameState == null) return;
        if (currentOwner == Owner.PLAYER) gameState.syncAllUnitsAPToEcs(true);
        else if (currentOwner == Owner.ENEMY) gameState.syncAllUnitsAPToEcs(false);
    }

    private void logApValuesForCurrentOwner() {
        if (gameState == null) return;
        if (currentOwner == Owner.PLAYER) logApValuesForEntities(gameState.getUnitsByFaction(com.keystone.tactics.components.FactionComponent.Faction.PLAYER), "Player");
        else if (currentOwner == Owner.ENEMY) logApValuesForEntities(gameState.getUnitsByFaction(com.keystone.tactics.components.FactionComponent.Faction.ENEMY), "Enemy");
    }

    private void logApValuesForEntities(java.util.List<Entity> entities, String label) {
        if (entities == null) return;
        for (Entity e : entities) {
            if (e == null) continue;
            int scAP = -1;
            var sc = e.getComponent(com.keystone.tactics.components.StatsComponent.class);
            if (sc != null) scAP = sc.currentAP;
            String msg = String.format("%s entity AP after refresh: entity=%s ecsAP=%d", label, e, scAP);
            LOGGER.info(msg);
        }
    }

    private void refreshAPForEntities(java.util.List<Entity> entities) {
        if (entities == null) return;
        for (Entity e : entities) {
            if (e == null) continue;

            boolean isStunned = isEntityStunned(e);

            var sc = e.getComponent(com.keystone.tactics.components.StatsComponent.class);
            if (sc != null) {
                if (isStunned) {
                    sc.currentAP = 0;
                    sc.hasAttacked = true;
                    if (LOGGER.isLoggable(java.util.logging.Level.FINE)) {
                        LOGGER.fine(String.format("STUN: Entity %s is stunned, AP=0 (max %d)",
                            e, sc.maxAP));
                    }
                } else {
                    sc.currentAP = sc.maxAP;
                    sc.hasAttacked = false;
                }
            }
        }
    }

    /**
     * Check if an entity has an active STUN status effect.
     */
    private boolean isEntityStunned(Entity e) {
        if (e == null) return false;

        var statusComp = e.getComponent(com.keystone.tactics.components.StatusComponent.class);
        if (statusComp == null || statusComp.statusEffects == null) {
            return false;
        }

        for (var effect : statusComp.statusEffects) {
            if (effect != null &&
                effect.getType() == com.keystone.tactics.effects.StatusEffectType.STUN &&
                !effect.isExpired()) {
                if (LOGGER.isLoggable(java.util.logging.Level.FINE)) {
                    LOGGER.fine(String.format("Found active STUN on entity %s: duration=%d",
                        e, effect.getDuration()));
                }
                return true;
            }
        }

        return false;
    }

    /**
     * Reset per-turn upgrade counters at the start of each turn.
     * Currently resets Combo Amplifier hit tracking for all entities.
     */
    private void resetPerTurnUpgradeCounters() {
        if (gameState == null || gameState.getEngine() == null) return;

        var allEntities = gameState.getEngine().getEntitiesFor(
            com.badlogic.ashley.core.Family.all(com.keystone.tactics.components.UnitReferenceComponent.class).get()
        );

        for (Entity entity : allEntities) {
            if (entity == null) continue;

            com.keystone.tactics.components.UpgradeComponent upgradeComp =
                entity.getComponent(com.keystone.tactics.components.UpgradeComponent.class);

            if (upgradeComp != null) {
                int currentTurn = gameState.getTurnNumber();
                if (upgradeComp.lastHitTurn < currentTurn) {
                    upgradeComp.timesHitThisTurn = 0;
                }
            }
        }
    }

    public void endTurn() {
        if (gameState != null) gameState.endTurn();
        switch (currentOwner) {
            case PLAYER -> startEnemyTurn();
            case ENEMY -> startPlayerTurn();
            case UNIT -> {
                if (gameState != null && currentUnit != null) {
                    var players = gameState.getUnitsByFaction(com.keystone.tactics.components.FactionComponent.Faction.PLAYER);
                    if (players.contains(currentUnit)) startEnemyTurn();
                    else startPlayerTurn();
                } else {
                    startPlayerTurn();
                }
            }
        }
    }
}
