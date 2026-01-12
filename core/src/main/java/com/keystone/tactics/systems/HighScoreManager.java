package com.keystone.tactics.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Manages persistent high score storage using libGDX Preferences.
 * Simple key-value persistence for tracking the player's best run.
 */
public class HighScoreManager {
    private static final String PREFS_NAME = "ProjectKeystoneScores";
    private static final String HIGH_SCORE_KEY = "highScore";
    private static final String HIGH_WAVE_KEY = "highWave";

    private final Preferences prefs;

    public HighScoreManager() {
        this.prefs = Gdx.app.getPreferences(PREFS_NAME);
    }

    /**
     * Get the current high score.
     */
    public int getHighScore() {
        return prefs.getInteger(HIGH_SCORE_KEY, 0);
    }

    /**
     * Get the highest wave reached.
     */
    public int getHighWave() {
        return prefs.getInteger(HIGH_WAVE_KEY, 0);
    }

    /**
     * Update the high wave if the new wave is higher.
     * Returns true if a new high wave was set.
     */
    public void updateHighWave(int newWave) {
        int currentHighWave = getHighWave();
        if (newWave > currentHighWave) {
            prefs.putInteger(HIGH_WAVE_KEY, newWave);
            prefs.flush();
        }
    }

}

