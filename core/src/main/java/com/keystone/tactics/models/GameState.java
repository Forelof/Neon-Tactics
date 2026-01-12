package com.keystone.tactics.models;

import com.keystone.tactics.components.*;
import com.keystone.tactics.interfaces.Grid;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.rendering.EffectRenderer;
import com.keystone.tactics.systems.StatusEffectSystem;
import com.keystone.tactics.audio.AudioManager;

import java.util.*;
import java.util.logging.Logger;

import static com.keystone.tactics.effects.StatusEffectType.STUN;

/**
 * GameState: ECS-first state holder with transitional domain fallbacks.
 */
public class GameState {
    private static final Logger LOGGER = Logger.getLogger(GameState.class.getName());

    private Grid grid;
    private boolean playerTurn = true;
    private int turnNumber = 1;
    private Engine engine;
    private final TurnManager turnManager;
    private com.keystone.tactics.rendering.EffectRenderer effectRenderer;
    private AudioManager audioManager;

    private final Map<String, Boolean> activeUpgrades = new HashMap<>();

    public enum Outcome { ONGOING, VICTORY, DEFEAT }
    private Outcome outcome = Outcome.ONGOING;

    public interface GameStateListener { void onVictory(GameState state); void onDefeat(GameState state); }
    private final List<GameStateListener> listeners = new ArrayList<>();

    public GameState() {
        this.turnManager = new TurnManager(this);
        this.turnManager.startPlayerTurn();
    }

    public GameState(Grid grid) {
        this.grid = grid;
        this.turnManager = new TurnManager(this);
        this.turnManager.startPlayerTurn();
    }

    public Grid getGrid() { return grid; }
    public void setGrid(Grid grid) { this.grid = grid; }


    public List<Entity> getUnitsByFaction(FactionComponent.Faction faction) {
        if (engine == null) return List.of();
        ImmutableArray<Entity> ents = engine.getEntitiesFor(Family.all(
                FactionComponent.class,
                StatsComponent.class,
                UnitReferenceComponent.class).get());
        List<Entity> results = new ArrayList<>();
        for (Entity ent : ents) {
            if (ent == null) continue;
            FactionComponent fc = ent.getComponent(FactionComponent.class);
            if (fc != null && fc.faction == faction) results.add(ent);
        }
        return results;
    }

    public TurnManager getTurnManager() { return turnManager; }

    public void setEngine(Engine engine) { this.engine = engine; }
    public Engine getEngine() { return engine; }

    public void setEffectRenderer(EffectRenderer effectRenderer) { this.effectRenderer = effectRenderer; }
    public EffectRenderer getEffectRenderer() { return effectRenderer; }

    public void setAudioManager(AudioManager audioManager) { this.audioManager = audioManager; }
    public AudioManager getAudioManager() { return audioManager; }

    public boolean isPlayerTurn() { return playerTurn; }
    public void setPlayerTurn(boolean playerTurn) { this.playerTurn = playerTurn; }
    public int getTurnNumber() { return turnNumber; }

    /**
     * Reset turn counter to 1 (used at wave start).
     */
    public void resetTurnCounter() {
        this.turnNumber = 1;
    }

    public void attachEngine(Engine engine) {
        if (engine == null) return;
        this.engine = engine;
    }

    /** Move an entity by enqueuing a MovementIntentComponent (ECS-first). */
    public void moveEntity(Entity ent, int x, int y) {
        if (ent == null) return;
        try {
            ent.remove(MovementIntentComponent.class);
        } catch (Exception e) {
            LOGGER.fine("Error removing MovementIntentComponent: " + e.getMessage());
        }
        MovementIntentComponent mic = new MovementIntentComponent(x, y);
        ent.add(mic);
    }


    public void tickStatuses() {
        if (engine != null) {
            try {
                StatusEffectSystem ses = engine.getSystem(StatusEffectSystem.class);
                if (ses != null) {
                    ses.tickAll();
                }
            } catch (Exception e) {
                LOGGER.warning("Error ticking status effects: " + e.getMessage());
            }
        }
    }

    private void applyEndOfTurnEffects() {
        if (engine == null) return;
        try {
            StatusEffectSystem ses = engine.getSystem(StatusEffectSystem.class);
            if (ses != null) {
                ImmutableArray<Entity> ents = engine.getEntitiesFor(Family.all(
                        UnitReferenceComponent.class,
                        StatusComponent.class).get());
                for (Entity ent : ents) {
                    if (ent == null) continue;
                    ses.applyEndOfTurnEffectsForEntity(ent);
                }
            }
        } catch (Exception e) {
            LOGGER.warning("Error in applyEndOfTurnEffects: " + e.getMessage());
        }
    }

    public void dealDamageToTarget(Target target, int amount) {
        applyDamage(target == null ? null : target.entity(), amount);
    }

    private void applyDamage(Entity ent, int amount) {
        if (ent == null || amount == 0) return;
        StatsComponent sc = ent.getComponent(StatsComponent.class);
        if (sc == null) return;
        sc.hp = Math.max(0, sc.hp - amount);
        if (sc.hp == 0 && engine != null) {
            try {
                engine.removeEntity(ent);
            } catch (Exception e) {
                LOGGER.warning("Error removing entity after death: " + e.getMessage());
            }
        }
    }

    public void applyStatusToTarget(Target target, StatusEffect status) {
        if (target == null || status == null) return;
        Entity ent = target.entity();
        if (ent != null) {
            try {
                StatusComponent sc = ent.getComponent(StatusComponent.class);
                if (sc == null) {
                    sc = new StatusComponent();
                    ent.add(sc);
                }
                sc.statusEffects.add(status);
            } catch (Exception e) {
                LOGGER.warning("Error applying status to target: " + e.getMessage());
            }
        }
    }

    public void endTurn() {
        applyEndOfTurnEffects();
        this.playerTurn = !this.playerTurn;
        this.turnNumber = this.turnNumber + 1;
        tickStatuses();
        checkForEndOfCombat();
    }

    public void addListener(GameStateListener l) {
        if (l == null) return;
        listeners.add(l);
    }

    private void checkForEndOfCombat() {
        if (outcome != Outcome.ONGOING) {
            return;
        }

        java.util.Optional<Outcome> detected = detectCombatOutcome();
        if (detected.isEmpty()) {
            return;
        }

        Outcome o = detected.get();
        if (o == Outcome.VICTORY) {
            notifyVictory();
        } else if (o == Outcome.DEFEAT) {
            notifyDefeat();
        }
    }

    private Optional<Outcome> detectCombatOutcome() {
        boolean anyPlayerAlive = anyAliveByFaction(FactionComponent.Faction.PLAYER);
        boolean anyEnemyAlive = anyAliveByFaction(FactionComponent.Faction.ENEMY);

        if (!anyEnemyAlive && anyPlayerAlive) {
            return Optional.of(Outcome.VICTORY);
        }

        if (!anyPlayerAlive && anyEnemyAlive) {
            return Optional.of(Outcome.DEFEAT);
        }

        if (!anyPlayerAlive) {
            return Optional.of(Outcome.DEFEAT);
        }

        return Optional.empty();
    }

    private boolean anyAliveByFaction(FactionComponent.Faction faction) {
        if (engine == null) return false;
        ImmutableArray<Entity> ents = engine.getEntitiesFor(Family.all(FactionComponent.class, com.keystone.tactics.components.StatsComponent.class).get());
        for (Entity ent : ents) {
            if (ent == null) continue;
            FactionComponent fc = ent.getComponent(FactionComponent.class);
            StatsComponent sc = ent.getComponent(StatsComponent.class);
            if (fc == null || sc == null) continue;
            if (fc.faction == faction && sc.hp > 0) return true;
        }
        return false;
    }

    private void notifyVictory() {
        outcome = Outcome.VICTORY;
        for (GameStateListener l : new ArrayList<>(listeners)) {
            try {
                l.onVictory(this);
            } catch (Exception e) {
                LOGGER.warning("Error notifying victory listener: " + e.getMessage());
            }
        }
    }

    private void notifyDefeat() {
        outcome = Outcome.DEFEAT;
        for (GameStateListener l : new ArrayList<>(listeners)) {
            try {
                l.onDefeat(this);
            } catch (Exception e) {
                LOGGER.warning("Error notifying defeat listener: " + e.getMessage());
            }
        }
    }

    /**
     * Sync AP values from domain Units into ECS StatsComponent for all entities of the given faction.
     * Used by TurnManager to refresh AP at the start of a turn.
     */
    public void syncAllUnitsAPToEcs(boolean syncPlayers) {
        if (engine == null) return;
        FactionComponent.Faction faction = syncPlayers ? FactionComponent.Faction.PLAYER : FactionComponent.Faction.ENEMY;
        ImmutableArray<Entity> ents = engine.getEntitiesFor(Family.all(
                FactionComponent.class,
                StatsComponent.class).get());
        for (Entity ent : ents) {
            if (ent == null) continue;
            FactionComponent fc = ent.getComponent(FactionComponent.class);
            StatsComponent sc = ent.getComponent(StatsComponent.class);
            if (fc == null || sc == null) continue;
            if (fc.faction != faction) continue;

            if (isEntityStunned(ent)) {
                sc.currentAP = 0;
                sc.hasAttacked = true;
                continue;
            }

            sc.currentAP = sc.maxAP;
            sc.hasAttacked = false;
        }
    }

    /**
     * Check if an entity has an active STUN status effect.
     */
    private boolean isEntityStunned(Entity e) {
        if (e == null) return false;

        var statusComp = e.getComponent(StatusComponent.class);
        if (statusComp == null || statusComp.statusEffects == null) return false;

        for (var effect : statusComp.statusEffects) {
            if (effect != null &&
                effect.getType() == STUN &&
                !effect.isExpired()) {
                return true;
            }
        }

        return false;
    }

    public void setUpgradeActive(String upgradeName, boolean active) {
        activeUpgrades.put(upgradeName, active);
    }

    public boolean isUpgradeActive(String upgradeName) {
        return activeUpgrades.getOrDefault(upgradeName, false);
    }

}

