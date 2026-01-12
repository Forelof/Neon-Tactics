package com.keystone.tactics;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.PooledEngine;
import com.badlogic.gdx.Game;
import com.keystone.tactics.systems.AbilitySystem;
import com.keystone.tactics.systems.MovementSystem;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.audio.AudioManager;
import com.keystone.tactics.screens.MainMenuScreen;
import java.util.logging.Level;
import java.util.logging.Logger;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class KeystoneGame extends Game {
    private static final Logger LOGGER = Logger.getLogger(KeystoneGame.class.getName());

    private final Engine injectedEngine;
    private Engine engine;
    private GameState gameState;
    private AudioManager audioManager;

    public KeystoneGame(Engine engine) {
        this.injectedEngine = engine;
    }
    @Override
    public void create() {
        try {
            Logger.getLogger("com.keystone.tactics.utilities.IntentDispatcher").setLevel(Level.WARNING);
            Logger.getLogger("com.keystone.tactics.systems.MovementSystem").setLevel(Level.WARNING);
            Logger.getLogger("com.keystone.tactics.models.TurnManager").setLevel(Level.WARNING);
        } catch (Exception e) {
            LOGGER.warning("Error setting log levels: " + e.getMessage());
        }

        this.engine = injectedEngine != null ? injectedEngine : new PooledEngine();

        this.gameState = new GameState();
        this.gameState.setEngine(this.engine);

        this.engine.addSystem(new AbilitySystem(gameState));
        this.engine.addSystem(new MovementSystem(gameState));

        this.audioManager = new AudioManager();
        this.audioManager.loadSounds();
        this.audioManager.loadMusic();
        this.audioManager.playMusic();

        setScreen(new MainMenuScreen(this));
    }

    @Override
    public void render() {
        float delta = com.badlogic.gdx.Gdx.graphics.getDeltaTime();
        if (engine != null) {
            engine.update(delta);
        }
        super.render();
    }

    @Override
    public void dispose() {
        super.dispose();
        if (audioManager != null) {
            audioManager.dispose();
        }
    }

    public GameState getGameState() { return gameState; }
    public Engine getEngine() { return engine; }
    public AudioManager getAudioManager() { return audioManager; }
}
