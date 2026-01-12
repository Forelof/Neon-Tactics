package com.keystone.tactics.rendering;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * Base class for visual effects with standard timing logic.
 * Eliminates boilerplate for elapsed/duration tracking.
 *
 * All visual effects should extend this class to gain automatic timing
 * management and utility methods for progress/alpha calculations.
 */
public abstract class BaseVisualEffect implements VisualEffect {
    protected float elapsed = 0f;
    protected final float duration;

    /**
     * Create a visual effect with the specified duration.
     *
     * @param duration Duration in seconds
     */
    protected BaseVisualEffect(float duration) {
        this.duration = duration;
    }

    @Override
    public void update(float delta) {
        elapsed += delta;
    }

    @Override
    public boolean isFinished() {
        return elapsed >= duration;
    }

    /**
     * Get normalized progress (0.0 to 1.0) of the effect.
     * Clamped to 1.0 if elapsed exceeds duration.
     *
     * @return Progress value from 0.0 (start) to 1.0 (end)
     */
    protected float getProgress() {
        return Math.min(1f, elapsed / duration);
    }

    /**
     * Get alpha value that fades out (1.0 to 0.0) over the effect duration.
     * Useful for effects that become more transparent over time.
     *
     * @return Alpha value from 1.0 (opaque) to 0.0 (transparent)
     */
    protected float getFadeOutAlpha() {
        return 1f - getProgress();
    }

    /**
     * Get alpha value that fades in (0.0 to 1.0) over the effect duration.
     * Useful for effects that become more opaque over time.
     *
     * @return Alpha value from 0.0 (transparent) to 1.0 (opaque)
     */
    protected float getFadeInAlpha() {
        return getProgress();
    }

}

