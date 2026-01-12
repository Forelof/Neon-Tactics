package com.keystone.tactics.rendering;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * Visual effect for floating score popups.
 * Shows point values that float upward and fade out.
 */
public class ScorePopupEffect extends BaseVisualEffect {
    private final int gridX;
    private final int gridY;
    private final String text;
    private final Color color;
    private static final float POPUP_DURATION = 1.2f;
    private static final float RISE_SPEED = 40f;

    /**
     * Create a score popup effect.
     * @param gridX Grid X coordinate
     * @param gridY Grid Y coordinate
     * @param points Score value to display
     * @param killTypeName Name of kill type (e.g., "Knockback", "Explosion")
     */
    public ScorePopupEffect(int gridX, int gridY, int points, String killTypeName) {
        super(POPUP_DURATION);
        this.gridX = gridX;
        this.gridY = gridY;
        this.text = "+" + points;

        this.color = getColorForKillType(killTypeName);
    }

    /**
     * Get neon color based on kill type.
     */
    private Color getColorForKillType(String killType) {
        if (killType == null) {
            return new Color(0xFFFF33FF);
        }

        return switch (killType.toLowerCase()) {
            case "knockback" -> new Color(0x00FFFFFF);
            case "explosion" -> new Color(0xFFB300FF);
            case "collision" -> new Color(0xFF2EC0FF);
            default -> new Color(0xFFFF33FF);
        };
    }

    @Override
    public void render(ShapeRenderer shapeRenderer, int originX, int originY, float cellSize) {
    }

    /**
     * Render the text popup using SpriteBatch.
     * Called separately by EffectRenderer.
     */
    public void renderText(SpriteBatch batch, BitmapFont font, int originX, int originY, float cellSize) {
        if (isFinished()) return;

        float centerX = originX + (gridX + 0.5f) * cellSize;
        float centerY = originY + (gridY + 0.5f) * cellSize;

        float offsetY = elapsed * RISE_SPEED;

        float fadeStart = POPUP_DURATION * 0.6f;
        float alpha = 1.0f;
        if (elapsed > fadeStart) {
            alpha = 1.0f - ((elapsed - fadeStart) / (POPUP_DURATION - fadeStart));
        }

        Color renderColor = new Color(color);
        renderColor.a = alpha;
        font.setColor(renderColor);

        float scale = 1.0f;
        if (elapsed < 0.15f) {
            scale = 1.0f + (0.3f * (elapsed / 0.15f));
        } else if (elapsed < 0.3f) {
            scale = 1.3f - (0.3f * ((elapsed - 0.15f) / 0.15f));
        }

        font.getData().setScale(scale);

        GlyphLayout layout = new GlyphLayout(font, text);
        float textX = centerX - layout.width / 2;
        float textY = centerY + offsetY;

        font.draw(batch, text, textX, textY);

        font.getData().setScale(1.0f);
        font.setColor(Color.WHITE);
    }
}

