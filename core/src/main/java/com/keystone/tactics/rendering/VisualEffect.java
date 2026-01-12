package com.keystone.tactics.rendering;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * Interface for visual effects that can be rendered on screen.
 * Effects have a duration and update/render each frame until completed.
 */
public interface VisualEffect {
    /**
     * Update the effect's animation state.
     * @param delta time since last frame in seconds
     */
    void update(float delta);

    /**
     * Render the effect using the provided ShapeRenderer.
     * @param shapeRenderer the renderer to use
     * @param originX the grid origin X in screen coordinates
     * @param originY the grid origin Y in screen coordinates
     * @param cellSize the size of each grid cell in pixels
     */
    void render(ShapeRenderer shapeRenderer, int originX, int originY, float cellSize);

    /**
     * Check if the effect has completed and should be removed.
     * @return true if the effect is finished
     */
    boolean isFinished();
}

