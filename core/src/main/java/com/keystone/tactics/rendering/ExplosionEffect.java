package com.keystone.tactics.rendering;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * Explosion effect for bombs and explosive abilities.
 * Color: Solar Orange (#FFB300) from the palette
 */
public class ExplosionEffect extends BaseVisualEffect {
    private final int x;
    private final int y;
    private final int radius;
    private final Color explosionColor = new Color(1f, 0.7f, 0f, 1f);
    private final Color flashColor = new Color(1f, 1f, 0.8f, 1f);

    public ExplosionEffect(int x, int y, int radius) {
        super(0.6f);
        this.x = x;
        this.y = y;
        this.radius = radius;
    }

    @Override
    public void render(ShapeRenderer shapeRenderer, int originX, int originY, float cellSize) {
        if (isFinished()) return;

        float progress = getProgress();
        float alpha = getFadeOutAlpha();
        float centerScreenX = originX + x * cellSize + cellSize / 2;
        float centerScreenY = originY + y * cellSize + cellSize / 2;

        if (progress < 0.2f) {
            float flashProgress = progress / 0.2f;
            float flashAlpha = 1f - flashProgress;
            float flashSize = cellSize * (1f + flashProgress * 0.5f);

            shapeRenderer.setColor(flashColor.r, flashColor.g, flashColor.b, flashAlpha);
            shapeRenderer.circle(centerScreenX, centerScreenY, flashSize * 0.5f);
        }

        float expandProgress = Math.min(1f, progress * 1.5f);
        float currentRadius = radius * cellSize * expandProgress;

        shapeRenderer.setColor(explosionColor.r, explosionColor.g, explosionColor.b, alpha * 0.6f);
        shapeRenderer.circle(centerScreenX, centerScreenY, currentRadius);

        if (currentRadius > 10) {
            float coreAlpha = alpha * 0.8f;
            shapeRenderer.setColor(explosionColor.r, explosionColor.g, explosionColor.b, coreAlpha);
            shapeRenderer.circle(centerScreenX, centerScreenY, currentRadius * 0.6f);
        }

        if (progress < 0.5f) {
            float centerAlpha = (1f - progress * 2f) * 0.9f;
            shapeRenderer.setColor(flashColor.r, flashColor.g, flashColor.b, centerAlpha);
            shapeRenderer.circle(centerScreenX, centerScreenY, currentRadius * 0.3f);
        }
    }
}

