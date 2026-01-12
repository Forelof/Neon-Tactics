package com.keystone.tactics.rendering;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.Gdx;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Manages and renders all active visual effects.
 * Effects are updated and rendered each frame, and removed when finished.
 * Supports both shape-based and text-based effects.
 */
public class EffectRenderer {
    private final List<VisualEffect> activeEffects;
    private final ShapeRenderer shapeRenderer;
    private final GridRenderer gridRenderer;

    public EffectRenderer(GridRenderer gridRenderer) {
        this.activeEffects = new CopyOnWriteArrayList<>();
        this.shapeRenderer = new ShapeRenderer();
        this.gridRenderer = gridRenderer;
    }

    /**
     * Add a new effect to be rendered.
     * @param effect the effect to add
     */
    public void addEffect(VisualEffect effect) {
        if (effect != null) {
            activeEffects.add(effect);
        }
    }

    /**
     * Add a damage flash effect at the specified grid position.
     */
    public void addDamageFlash(int x, int y) {
        addEffect(new DamageFlashEffect(x, y));
    }

    /**
     * Add a shockwave ring effect at the specified grid position.
     */
    public void addShockwave(int x, int y, int radius) {
        addEffect(new ShockwaveRingEffect(x, y, radius));
    }

    /**
     * Add an explosion effect at the specified grid position.
     */
    public void addExplosion(int x, int y, int radius) {
        addEffect(new ExplosionEffect(x, y, radius));
    }

    /**
     * Add a knockback indicator effect showing movement from start to end.
     */
    public void addKnockbackIndicator(int startX, int startY, int endX, int endY) {
        addEffect(new KnockbackIndicatorEffect(startX, startY, endX, endY));
    }

    /**
     * Add a score popup effect showing points gained.
     */
    public void addScorePopup(int x, int y, int points, String killTypeName) {
        addEffect(new ScorePopupEffect(x, y, points, killTypeName));
    }

    /**
     * Add a combo popup effect showing combo count and multiplier.
     */
    public void addComboPopup(int x, int y, int comboCount, int multiplier) {
        addEffect(new ComboPopupEffect(x, y, comboCount, multiplier));
    }

    /**
     * Update all active effects and remove finished ones.
     * @param delta time since last frame in seconds
     */
    public void update(float delta) {
        for (VisualEffect effect : activeEffects) {
            effect.update(delta);
        }

        activeEffects.removeIf(VisualEffect::isFinished);
    }

    /**
     * Render all active effects (shape-based only).
     * Call renderText() separately to render text-based effects.
     */
    public void render() {
        if (activeEffects.isEmpty() || gridRenderer == null) {
            return;
        }

        if (Gdx.graphics != null) {
            shapeRenderer.getProjectionMatrix().setToOrtho2D(
                0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight()
            );
            shapeRenderer.updateMatrices();
        }

        Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(
            com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA,
            com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA
        );

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (VisualEffect effect : activeEffects) {
            effect.render(shapeRenderer,
                gridRenderer.getOriginX(),
                gridRenderer.getOriginY(),
                gridRenderer.getCellSize());
        }
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        for (VisualEffect effect : activeEffects) {
            effect.render(shapeRenderer,
                gridRenderer.getOriginX(),
                gridRenderer.getOriginY(),
                gridRenderer.getCellSize());
        }
        shapeRenderer.end();

        Gdx.gl.glDisable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
    }

    /**
     * Render text-based effects (score popups, combo popups).
     * Must be called while SpriteBatch is active.
     * @param batch SpriteBatch to render with
     * @param font BitmapFont to use for text
     */
    public void renderText(SpriteBatch batch, BitmapFont font) {
        if (activeEffects.isEmpty() || gridRenderer == null) {
            return;
        }

        for (VisualEffect effect : activeEffects) {
            if (effect instanceof ScorePopupEffect) {
                ((ScorePopupEffect) effect).renderText(batch, font,
                    gridRenderer.getOriginX(),
                    gridRenderer.getOriginY(),
                    gridRenderer.getCellSize());
            } else if (effect instanceof ComboPopupEffect) {
                ((ComboPopupEffect) effect).renderText(batch, font,
                    gridRenderer.getOriginX(),
                    gridRenderer.getOriginY(),
                    gridRenderer.getCellSize());
            }
        }
    }

    /**
     * Clear all active effects.
     */
    public void clear() {
        activeEffects.clear();
    }

    /**
     * Dispose of resources.
     */
    public void dispose() {
        try {
            shapeRenderer.dispose();
        } catch (Exception _) {
            // Already disposed - ignore
        }
        activeEffects.clear();
    }
}

