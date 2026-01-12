package com.keystone.tactics.rendering;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * Flash effect for damage - pulses the target cell with a color.
 * Color: Solar Orange (#FFB300) from the palette
 */
public class DamageFlashEffect extends BaseVisualEffect {
    private final int x;
    private final int y;
    private final Color flashColor = new Color(1f, 0.7f, 0f, 1f);

    public DamageFlashEffect(int x, int y) {
        super(0.3f);
        this.x = x;
        this.y = y;
    }

    @Override
    public void render(ShapeRenderer shapeRenderer, int originX, int originY, float cellSize) {
        if (isFinished()) return;

        float progress = getProgress();
        float alpha = getFadeOutAlpha();

        float scale = 1f + (float) Math.sin(progress * Math.PI) * 0.3f;

        float centerX = originX + x * cellSize + cellSize / 2;
        float centerY = originY + y * cellSize + cellSize / 2;
        float size = cellSize * scale;

        shapeRenderer.setColor(flashColor.r, flashColor.g, flashColor.b, alpha * 0.7f);
        shapeRenderer.rect(centerX - size / 2, centerY - size / 2, size, size);
    }
}

