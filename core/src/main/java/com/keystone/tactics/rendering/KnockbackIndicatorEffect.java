package com.keystone.tactics.rendering;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.Gdx;

/**
 * Knockback direction indicator - shows the direction of knockback with an arrow/trail.
 * Color: Neon White (#E0FFFF) from the palette
 */
public class KnockbackIndicatorEffect extends BaseVisualEffect {
    private final int startX;
    private final int startY;
    private final int endX;
    private final int endY;
    private final Color trailColor = new Color(0.88f, 1f, 1f, 1f);

    public KnockbackIndicatorEffect(int startX, int startY, int endX, int endY) {
        super(0.4f);
        this.startX = startX;
        this.startY = startY;
        this.endX = endX;
        this.endY = endY;
    }

    @Override
    public void render(ShapeRenderer shapeRenderer, int originX, int originY, float cellSize) {
        if (isFinished()) return;

        float progress = getProgress();
        float alpha = getFadeOutAlpha();

        float startScreenX = originX + startX * cellSize + cellSize / 2;
        float startScreenY = originY + startY * cellSize + cellSize / 2;
        float endScreenX = originX + endX * cellSize + cellSize / 2;
        float endScreenY = originY + endY * cellSize + cellSize / 2;

        float currentX = startScreenX + (endScreenX - startScreenX) * progress;
        float currentY = startScreenY + (endScreenY - startScreenY) * progress;

        Gdx.gl.glLineWidth(4f);

        shapeRenderer.setColor(trailColor.r, trailColor.g, trailColor.b, alpha * 0.8f);
        shapeRenderer.line(startScreenX, startScreenY, currentX, currentY);

        float angle = (float) Math.atan2(endScreenY - startScreenY, endScreenX - startScreenX);
        float arrowSize = 8f;

        float arrowX1 = currentX - arrowSize * (float) Math.cos(angle - Math.PI / 6);
        float arrowY1 = currentY - arrowSize * (float) Math.sin(angle - Math.PI / 6);
        float arrowX2 = currentX - arrowSize * (float) Math.cos(angle + Math.PI / 6);
        float arrowY2 = currentY - arrowSize * (float) Math.sin(angle + Math.PI / 6);

        shapeRenderer.setColor(trailColor.r, trailColor.g, trailColor.b, alpha);
        shapeRenderer.line(currentX, currentY, arrowX1, arrowY1);
        shapeRenderer.line(currentX, currentY, arrowX2, arrowY2);

        if (progress > 0.7f) {
            float impactProgress = (progress - 0.7f) / 0.3f;
            float impactRadius = cellSize * 0.3f * impactProgress;
            float impactAlpha = (1f - impactProgress) * alpha;

            shapeRenderer.setColor(trailColor.r, trailColor.g, trailColor.b, impactAlpha * 0.6f);
            shapeRenderer.circle(endScreenX, endScreenY, impactRadius);
        }

        Gdx.gl.glLineWidth(1f);
    }
}

