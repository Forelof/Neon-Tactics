package com.keystone.tactics.systems;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.components.StatsComponent;
import com.keystone.tactics.components.UpgradeComponent;
import com.keystone.tactics.factories.EnemyFactory;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.audio.AudioManager;
import com.keystone.tactics.interfaces.Grid;

import java.util.List;
import java.util.logging.Logger;

/**
 * WaveSpawner manages wave progression and enemy spawning.
 * Tracks wave number, detects wave completion, and spawns new waves.
 * Integrates procedural layout generation for fresh arena configurations each wave.
 */
public class WaveSpawner {
    private static final Logger LOGGER = Logger.getLogger(WaveSpawner.class.getName());

    private final GameState gameState;
    private final GridSystem gridSystem;
    private final UpgradeManager upgradeManager;
    private final LayoutGenerator layoutGenerator;
    private int currentWave = 0;
    private boolean waveInProgress = false;
    private boolean waitingForUpgradeSelection = false;
    private int playerUnitsAtWaveStart = 0;

    public WaveSpawner(GameState gameState, GridSystem gridSystem, Grid grid) {
        this.gameState = gameState;
        this.gridSystem = gridSystem;
        this.upgradeManager = new UpgradeManager(gameState);

        HazardSystem hazardSystem = gameState.getEngine() != null
            ? gameState.getEngine().getSystem(HazardSystem.class)
            : null;
        this.layoutGenerator = new LayoutGenerator(gridSystem, hazardSystem, grid);
    }


    /**
     * Start the first wave.
     */
    public void startFirstWave() {
        spawnWave(1);
    }

    /**
     * Update wave state - should be called each frame or turn.
     * Checks if wave is complete and spawns next wave.
     */
    public void update() {
        if (!waveInProgress) return;

        if (areAllEnemiesDefeated()) {
            onWaveCleared();
        }
    }

    /**
     * Check if all enemies are defeated.
     */
    private boolean areAllEnemiesDefeated() {
        List<Entity> enemies = gameState.getUnitsByFaction(FactionComponent.Faction.ENEMY);
        return enemies.isEmpty();
    }

    /**
     * Called when a wave is cleared.
     */
    private void onWaveCleared() {
        waveInProgress = false;

        playWaveEndSound();

        int currentPlayerUnits = gameState.getUnitsByFaction(FactionComponent.Faction.PLAYER).size();
        if (currentPlayerUnits == playerUnitsAtWaveStart && gameState.getEngine() != null) {
            ScoringSystem scoringSystem = gameState.getEngine().getSystem(ScoringSystem.class);
            if (scoringSystem != null) {
                scoringSystem.awardPerfectWave();
                LOGGER.info("PERFECT WAVE! No units lost");
            }
        }

        upgradeManager.generateUpgradeChoices();
        waitingForUpgradeSelection = true;
        LOGGER.info("Waiting for player to select upgrade");
    }

    /**
     * Spawn the next wave.
     */
    public void spawnNextWave() {
        if (waveInProgress) {
            LOGGER.warning("Cannot spawn next wave - wave already in progress");
            return;
        }

        int nextWave = currentWave + 1;
        spawnWave(nextWave);
    }

    /**
     * Spawn a specific wave number.
     * WAVE-BASED REGENERATION HOOK:
     * This method implements automatic map regeneration for each wave:
     * 1. Clear old walls and hazards from previous wave
     * 2. Generate new procedural layout (walls + hazards)
     * 3. Validate layout connectivity and safety rules
     * 4. Spawn enemies into the fresh layout
     * This ensures every wave has a unique, fair, and challenging tactical layout.
     */
    private void spawnWave(int waveNumber) {
        if (gameState.getEngine() == null) {
            LOGGER.warning("Cannot spawn wave - engine is null");
            return;
        }

        currentWave = waveNumber;
        waveInProgress = true;

        playWaveStartSound();

        if (layoutGenerator != null) {
            layoutGenerator.generateLayout(waveNumber);
        }

        playerUnitsAtWaveStart = gameState.getUnitsByFaction(FactionComponent.Faction.PLAYER).size();

        resetTurnSystemForWave();

        resetPerWaveUpgradeFlags();

        List<Entity> enemies = EnemyFactory.spawnWave(gameState.getEngine(), waveNumber);

        for (Entity enemy : enemies) {
            PositionComponent pc = enemy.getComponent(PositionComponent.class);
            if (pc != null && gridSystem != null) {
                gridSystem.setOccupant(pc.x, pc.y, enemy);
            }
        }
    }

    /**
     * Get the current wave number.
     */
    public int getCurrentWave() {
        return currentWave;
    }

    /**
     * Get the number of remaining enemies.
     */
    public int getRemainingEnemyCount() {
        List<Entity> enemies = gameState.getUnitsByFaction(FactionComponent.Faction.ENEMY);
        return enemies.size();
    }

    /**
     * Check if waiting for upgrade selection.
     */
    public boolean isWaitingForUpgradeSelection() {
        return waitingForUpgradeSelection;
    }

    /**
     * Get the upgrade manager.
     */
    public UpgradeManager getUpgradeManager() {
        return upgradeManager;
    }

    /**
     * Select an upgrade and advance to the next wave.
     *
     * @param upgradeIndex Index of the upgrade to select (0-2)
     */
    public void selectUpgradeAndContinue(int upgradeIndex) {
        if (!waitingForUpgradeSelection) {
            LOGGER.warning("Not waiting for upgrade selection");
            return;
        }

        boolean success = upgradeManager.applyUpgrade(upgradeIndex);
        if (success) {
            waitingForUpgradeSelection = false;
            spawnNextWave();
        } else {
            LOGGER.warning("Failed to apply upgrade");
        }
    }

    /**
     * Play wave start sound effect.
     */
    private void playWaveStartSound() {
        try {
            AudioManager audioManager = gameState.getAudioManager();
            if (audioManager != null) {
                audioManager.play(AudioManager.SoundEffect.WAVE_START);
            }
        } catch (Exception ex) {
            LOGGER.fine("Failed to play wave start sound: " + ex.getMessage());
        }
    }

    /**
     * Play wave end sound effect.
     */
    private void playWaveEndSound() {
        try {
            AudioManager audioManager = gameState.getAudioManager();
            if (audioManager != null) {
                audioManager.play(AudioManager.SoundEffect.WAVE_END);
            }
        } catch (Exception ex) {
            LOGGER.fine("Failed to play wave end sound: " + ex.getMessage());
        }
    }

    /**
     * Reset turn counter to 1 for new wave flags for all player units.
     * Called at the start of each wave to ensure upgrades reset properly.
     */
    private void resetPerWaveUpgradeFlags() {
        if (gameState == null) return;

        for (Entity entity : gameState.getUnitsByFaction(FactionComponent.Faction.PLAYER)) {
            UpgradeComponent upgradeComp =
                entity.getComponent(UpgradeComponent.class);
            if (upgradeComp != null) {
                upgradeComp.usedEfficientCastingThisWave = false;
            }
        }
    }

    /**
     * Reset turn system for new wave: reset turn counter to 1, refresh all player AP, and start player's turn.
     * Called at the start of each wave to ensure clean turn state.
     */
    private void resetTurnSystemForWave() {
        if (gameState == null) return;

        gameState.resetTurnCounter();
        LOGGER.info("Turn counter reset to 1 for new wave");

        for (Entity entity : gameState.getUnitsByFaction(FactionComponent.Faction.PLAYER)) {
            StatsComponent stats = entity.getComponent(StatsComponent.class);
            if (stats != null) {
                stats.currentAP = stats.maxAP;
                stats.hasAttacked = false;
            }
        }
        LOGGER.info("Refreshed AP for all player units");

        if (gameState.getTurnManager() != null) {
            gameState.getTurnManager().startPlayerTurn();
            LOGGER.info("Started player's turn for new wave");
        }
    }
}

