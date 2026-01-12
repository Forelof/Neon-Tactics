package com.keystone.tactics.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.audio.Music;

import java.util.EnumMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * AudioManager handles loading and playing sound effects and background music.
 * Provides simple audio cues for actions without full sound design.
 */
public class AudioManager {
    private static final Logger LOGGER = Logger.getLogger(AudioManager.class.getName());

    private final Map<SoundEffect, Sound> sounds = new EnumMap<>(SoundEffect.class);
    private Music backgroundMusic;
    private boolean enabled = true;
    private float volume = 0.7f;
    private float musicVolume = 0.25f;
    private static final boolean MUSIC_ENABLED = true;

    public enum SoundEffect {
        HIT("audio/hit.ogg"),
        EXPLOSION("audio/explosion.ogg"),
        CLICK("audio/click.ogg"),
        WAVE_START("audio/waveStart.ogg"),
        WAVE_END("audio/waveEnd.ogg");

        private final String path;

        SoundEffect(String path) {
            this.path = path;
        }

        public String getPath() {
            return path;
        }
    }

    /**
     * Initialize and load all sound effects.
     */
    public void loadSounds() {
        for (SoundEffect effect : SoundEffect.values()) {
            try {
                Sound sound = Gdx.audio.newSound(Gdx.files.internal(effect.getPath()));
                sounds.put(effect, sound);
                LOGGER.info("Loaded sound: " + effect.name() + " from " + effect.getPath());
            } catch (Exception e) {
                LOGGER.warning("Failed to load sound: " + effect.name() + " - " + e.getMessage());
            }
        }
    }

    /**
     * Load and prepare background music.
     */
    public void loadMusic() {
        try {
            backgroundMusic = Gdx.audio.newMusic(Gdx.files.internal("audio/backgroundMusic.mp3"));
            backgroundMusic.setLooping(true);
            backgroundMusic.setVolume(musicVolume);
            LOGGER.info("Loaded background music from audio/backgroundMusic.mp3");
        } catch (Exception e) {
            LOGGER.warning("Failed to load background music: " + e.getMessage());
        }
    }

    /**
     * Start playing background music.
     */
    public void playMusic() {
        if (backgroundMusic != null && MUSIC_ENABLED && !backgroundMusic.isPlaying()) {
                backgroundMusic.play();
                LOGGER.info("Started background music");
            }

    }

    /**
     * Set music volume (0.0 to 1.0).
     */
    public void setMusicVolume(float volume) {
        this.musicVolume = Math.clamp(volume, 0f, 1f);
        if (backgroundMusic != null) {
            backgroundMusic.setVolume(this.musicVolume);
        }
    }

    /**
     * Get current music volume (0.0 to 1.0).
     */
    public float getMusicVolume() {
        return musicVolume;
    }

    /**
     * Check if music is enabled.
     */
    public boolean isMusicEnabled() {
        return MUSIC_ENABLED;
    }

    /**
     * Play a sound effect at the configured volume.
     */
    public void play(SoundEffect effect) {
        if (!enabled) return;

        Sound sound = sounds.get(effect);
        if (sound != null) {
            sound.play(volume);
        }
    }

    /**
     * Set the master volume for all sounds (0.0 to 1.0).
     */
    public void setVolume(float volume) {
        this.volume = Math.clamp(volume, 0f, 1f);
    }

    /**
     * Get the current master volume (0.0 to 1.0).
     */
    public float getVolume() {
        return volume;
    }

    /**
     * Enable or disable all sound effects.
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Check if audio is enabled.
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Dispose of all loaded sounds and music. Call this when the game is shutting down.
     */
    public void dispose() {
        for (Sound sound : sounds.values()) {
            if (sound != null) {
                sound.dispose();
            }
        }
        sounds.clear();

        if (backgroundMusic != null) {
            backgroundMusic.stop();
            backgroundMusic.dispose();
            backgroundMusic = null;
        }

        LOGGER.info("Disposed all audio resources");
    }
}

