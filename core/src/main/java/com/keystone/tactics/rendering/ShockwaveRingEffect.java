package com.keystone.tactics.rendering;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.Gdx;

/**
 * Expanding ring effect for AOE abilities.
 * Color: Arc Blue (#1E90FF) from the palette
 */
public class ShockwaveRingEffect extends BaseVisualEffect {
    private final int centerX;
    private final int centerY;
    private final int radius;
    private final Color ringColor = new Color(0.12f, 0.56f, 1f, 1f);

    public ShockwaveRingEffect(int centerX, int centerY, int radius) {
        super(0.5f);
        this.centerX = centerX;
        this.centerY = centerY;
        this.radius = radius;
    }

    @Override
    public void render(ShapeRenderer shapeRenderer, int originX, int originY, float cellSize) {
        if (isFinished()) return;

        float progress = getProgress();
        float alpha = getFadeOutAlpha();
        float currentRadius = radius * cellSize * progress;

        float centerScreenX = originX + centerX * cellSize + cellSize / 2;
        float centerScreenY = originY + centerY * cellSize + cellSize / 2;

        Gdx.gl.glLineWidth(3f);

        shapeRenderer.setColor(ringColor.r, ringColor.g, ringColor.b, alpha * 0.8f);
        shapeRenderer.circle(centerScreenX, centerScreenY, currentRadius);

        if (currentRadius > 10) {
            shapeRenderer.setColor(ringColor.r, ringColor.g, ringColor.b, alpha * 0.4f);
            shapeRenderer.circle(centerScreenX, centerScreenY, currentRadius - 5);
        }

        Gdx.gl.glLineWidth(1f);
    }
}

