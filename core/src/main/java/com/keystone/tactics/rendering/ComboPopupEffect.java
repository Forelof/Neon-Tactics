package com.keystone.tactics.rendering;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * Visual effect for combo multiplier popups.
 * Shows combo count with scaling and color based on combo size.
 */
public class ComboPopupEffect extends BaseVisualEffect {
    private final int gridX;
    private final int gridY;
    private final String text;
    private final Color color;
    private static final float COMBO_DURATION = 1.5f; // Slightly longer than score popups
    private static final float RISE_SPEED = 30f; // Slower rise for combo displays

    private static final int BIG_COMBO = 5;
    private static final int HUGE_COMBO = 10;

    /**
     * Create a combo popup effect.
     * @param gridX Grid X coordinate
     * @param gridY Grid Y coordinate
     * @param comboCount Current combo count
     * @param multiplier Current score multiplier
     */
    public ComboPopupEffect(int gridX, int gridY, int comboCount, int multiplier) {
        super(COMBO_DURATION);
        this.gridX = gridX;
        this.gridY = gridY;
        this.text = comboCount + " COMBO! x" + multiplier;
        this.color = getColorForComboSize(comboCount);
    }

    /**
     * Get color based on combo size - bigger combos get more intense colors.
     */
    private Color getColorForComboSize(int comboCount) {
        if (comboCount >= HUGE_COMBO) {
            return new Color(0xFF2EC0FF);
        } else if (comboCount >= BIG_COMBO) {
            return new Color(0xFFB300FF);
        } else {
            return new Color(0xFFFF33FF);
        }
    }

    @Override
    public void render(ShapeRenderer shapeRenderer, int originX, int originY, float cellSize) {
    }

    /**
     * Render the combo popup using SpriteBatch.
     * Called separately by EffectRenderer.
     */
    public void renderText(SpriteBatch batch, BitmapFont font, int originX, int originY, float cellSize) {
        if (isFinished()) return;

        float centerX = originX + (gridX + 0.5f) * cellSize + 30f;
        float centerY = originY + (gridY + 0.5f) * cellSize;

        float offsetY = elapsed * RISE_SPEED;

        float fadeStart = COMBO_DURATION * 0.6f;
        float alpha = 1.0f;
        if (elapsed > fadeStart) {
            alpha = 1.0f - ((elapsed - fadeStart) / (COMBO_DURATION - fadeStart));
        }

        Color renderColor = new Color(color);
        renderColor.a = alpha;
        font.setColor(renderColor);

        float scale = getScale();

        font.getData().setScale(scale);

        GlyphLayout layout = new GlyphLayout(font, text);
        float textX = centerX - layout.width / 2;
        float textY = centerY + offsetY;

        font.draw(batch, text, textX, textY);

        font.getData().setScale(1.0f);
        font.setColor(Color.WHITE);
    }

    private float getScale() {
        float scale;
        if (elapsed < 0.2f) {
            scale = 1.2f + (0.6f * (elapsed / 0.2f));
        } else if (elapsed < 0.4f) {
            scale = 1.8f - (0.3f * ((elapsed - 0.2f) / 0.2f));
        } else if (elapsed < 0.6f) {
            scale = 1.5f - (0.2f * ((elapsed - 0.4f) / 0.2f));
        } else {
            scale = 1.3f;
        }
        return scale;
    }
}

