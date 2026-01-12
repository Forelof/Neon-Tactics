package com.keystone.tactics.rendering;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.components.StatusComponent;
import com.keystone.tactics.effects.StatusEffectType;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.models.StatusEffect;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Renders status effect indicators (buffs/debuffs) on units.
 * Displays small icons above units showing active status effects with their remaining duration.
 */
public class StatusEffectRenderer {
    private static final Logger LOGGER = Logger.getLogger(StatusEffectRenderer.class.getName());

    private final GameState state;
    private final int cellSize;
    private final GridRenderer gridRenderer;
    private final ShapeRenderer shapeRenderer;

    private final Color buffColor = new Color(0.2f, 0.9f, 0.3f, 0.9f);
    private final Color debuffColor = new Color(0.9f, 0.2f, 0.2f, 0.9f);
    private final Color neutralColor = new Color(0.8f, 0.8f, 0.2f, 0.9f);
    private final Color textColor = new Color(1f, 1f, 1f, 1f);
    private final Color iconBg = new Color(0.1f, 0.1f, 0.1f, 0.8f);

    private static final float ICON_SIZE = 14f;
    private static final float ICON_SPACING = 2f;
    private static final float TEXT_SCALE = 0.6f;

    private static final Map<StatusEffectType, EffectDisplayInfo> EFFECT_DISPLAY = new EnumMap<>(StatusEffectType.class);

    static {
        EFFECT_DISPLAY.put(StatusEffectType.STUN, new EffectDisplayInfo("⚡", false, "Stun"));
        EFFECT_DISPLAY.put(StatusEffectType.ROOT, new EffectDisplayInfo("⚓", false, "Root"));
        EFFECT_DISPLAY.put(StatusEffectType.SLOW, new EffectDisplayInfo("❄", false, "Slow"));
        EFFECT_DISPLAY.put(StatusEffectType.VULNERABLE, new EffectDisplayInfo("⬇", false, "Vuln"));
        EFFECT_DISPLAY.put(StatusEffectType.BLEED, new EffectDisplayInfo("♥", false, "Bleed"));
        EFFECT_DISPLAY.put(StatusEffectType.DEBUFF_ATTACK, new EffectDisplayInfo("⚔", false, "Weak"));

        EFFECT_DISPLAY.put(StatusEffectType.BUFF_ATTACK, new EffectDisplayInfo("⚔", true, "Str"));
        EFFECT_DISPLAY.put(StatusEffectType.BUFF_DEFENSE, new EffectDisplayInfo("▣", true, "Def"));
        EFFECT_DISPLAY.put(StatusEffectType.SHIELD, new EffectDisplayInfo("◈", true, "Shield"));

        EFFECT_DISPLAY.put(StatusEffectType.CUSTOM, new EffectDisplayInfo("?", null, "Custom"));
    }

    /**
     * @param isBuff null = neutral
     */
    private record EffectDisplayInfo(String symbol, Boolean isBuff, String shortName) {
    }

    public StatusEffectRenderer(GameState state, int cellSize, GridRenderer gridRenderer) {
        this.state = state;
        this.cellSize = cellSize;
        this.gridRenderer = gridRenderer;
        this.shapeRenderer = new ShapeRenderer();
    }

    /**
     * Render status effect indicators above all units that have active effects.
     * Should be called after units are rendered.
     *
     * @param batch SpriteBatch for text rendering (must not be active when called)
     * @param font BitmapFont for rendering text
     */
    public void render(SpriteBatch batch, BitmapFont font) {
        if (state == null || state.getEngine() == null) return;

        var engine = state.getEngine();
        var entities = engine.getEntitiesFor(Family.all(
                PositionComponent.class,
                StatusComponent.class
        ).get());

        if (entities.size() == 0) return;

        int originX = gridRenderer != null ? gridRenderer.getOriginX() : 0;
        int originY = gridRenderer != null ? gridRenderer.getOriginY() : 0;

        renderEffectBackgrounds(entities, originX, originY);

        renderEffectSymbols(entities, originX, originY, batch, font);
    }

    /**
     * Render colored backgrounds for status effect icons.
     */
    private void renderEffectBackgrounds(Iterable<Entity> entities, int originX, int originY) {
        try {
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

            for (Entity entity : entities) {
                PositionComponent pos = entity.getComponent(PositionComponent.class);
                StatusComponent status = entity.getComponent(StatusComponent.class);

                if (pos == null || status == null || status.statusEffects.isEmpty()) continue;

                float baseX = originX + pos.x * cellSize + cellSize * 0.5f;
                float baseY = originY + pos.y * cellSize + cellSize + 4;

                renderEffectIconsForUnit(status.statusEffects, baseX, baseY);
            }

            shapeRenderer.end();
        } catch (Exception e) {
            LOGGER.warning("Error rendering effect icons: " + e.getMessage());
            try {
                shapeRenderer.end();
            } catch (Exception e2) {
                LOGGER.warning("Error ending shape renderer after exception: " + e2.getMessage());
            }
        }
    }

    /**
     * Render effect icons for a single unit.
     */
    private void renderEffectIconsForUnit(List<StatusEffect> effects, float baseX, float baseY) {
        int iconCount = Math.min(effects.size(), 5);
        float totalWidth = iconCount * (ICON_SIZE + ICON_SPACING) - ICON_SPACING;
        float startX = baseX - totalWidth * 0.5f;

        for (int i = 0; i < iconCount; i++) {
            StatusEffect effect = effects.get(i);
            float iconX = startX + i * (ICON_SIZE + ICON_SPACING);

            shapeRenderer.setColor(iconBg);
            shapeRenderer.rect(iconX, baseY, ICON_SIZE, ICON_SIZE);

            drawStatusEffectIcon(effect.getType(), iconX, baseY);
        }
    }

    /**
     * Draw a unique visual icon for each status effect type.
     * Each effect has a distinct shape/pattern for instant recognition.
     */
    private void drawStatusEffectIcon(StatusEffectType type, float x, float y) {
        float cx = x + ICON_SIZE * 0.5f;
        float cy = y + ICON_SIZE * 0.5f;
        float size = ICON_SIZE - 4;

        Color effectColor = getEffectColor(type);
        shapeRenderer.setColor(effectColor);

        switch (type) {
            case STUN:
                shapeRenderer.setColor(1f, 1f, 0f, 0.9f);
                shapeRenderer.triangle(
                    cx, cy + size * 0.4f,
                    cx - size * 0.3f, cy,
                    cx + size * 0.1f, cy
                );
                shapeRenderer.triangle(
                    cx, cy - size * 0.4f,
                    cx - size * 0.1f, cy,
                    cx + size * 0.3f, cy
                );
                break;

            case ROOT:
                shapeRenderer.setColor(0.6f, 0.4f, 0.2f, 0.9f);
                shapeRenderer.rect(cx - size * 0.15f, cy - size * 0.3f, size * 0.3f, size * 0.6f);
                shapeRenderer.circle(cx, cy + size * 0.25f, size * 0.15f);
                shapeRenderer.circle(cx, cy - size * 0.25f, size * 0.15f);
                break;

            case SLOW:
                shapeRenderer.setColor(0.5f, 0.8f, 1f, 0.9f);
                float snowSize = size * 0.4f;
                shapeRenderer.rectLine(cx, cy - snowSize, cx, cy + snowSize, 1.5f);
                shapeRenderer.rectLine(cx - snowSize, cy, cx + snowSize, cy, 1.5f);
                shapeRenderer.rectLine(cx - snowSize * 0.7f, cy - snowSize * 0.7f,
                                      cx + snowSize * 0.7f, cy + snowSize * 0.7f, 1.5f);
                shapeRenderer.rectLine(cx - snowSize * 0.7f, cy + snowSize * 0.7f,
                                      cx + snowSize * 0.7f, cy - snowSize * 0.7f, 1.5f);
                break;

            case VULNERABLE:
                shapeRenderer.setColor(1f, 0.5f, 0f, 0.9f);
                shapeRenderer.triangle(
                    cx, cy - size * 0.4f,
                    cx - size * 0.3f, cy + size * 0.2f,
                    cx + size * 0.3f, cy + size * 0.2f
                );
                shapeRenderer.rect(cx - size * 0.1f, cy, size * 0.2f, size * 0.3f);
                break;

            case BLEED:
                shapeRenderer.setColor(0.8f, 0f, 0f, 0.9f);
                shapeRenderer.circle(cx, cy - size * 0.1f, size * 0.25f);
                shapeRenderer.triangle(
                    cx, cy - size * 0.1f,
                    cx - size * 0.2f, cy + size * 0.3f,
                    cx + size * 0.2f, cy + size * 0.3f
                );
                break;

            case DEBUFF_ATTACK:
                shapeRenderer.setColor(0.9f, 0.3f, 0.3f, 0.9f);
                shapeRenderer.triangle(
                    cx, cy + size * 0.4f,
                    cx - size * 0.2f, cy - size * 0.2f,
                    cx + size * 0.2f, cy - size * 0.2f
                );
                shapeRenderer.rectLine(cx - size * 0.3f, cy - size * 0.3f,
                                      cx + size * 0.3f, cy + size * 0.3f, 2f);
                shapeRenderer.rectLine(cx - size * 0.3f, cy + size * 0.3f,
                                      cx + size * 0.3f, cy - size * 0.3f, 2f);
                break;

            case BUFF_ATTACK:
                shapeRenderer.setColor(1f, 0.3f, 0.3f, 0.9f);
                shapeRenderer.triangle(
                    cx, cy + size * 0.4f,
                    cx - size * 0.2f, cy,
                    cx + size * 0.2f, cy
                );
                shapeRenderer.rect(cx - size * 0.08f, cy - size * 0.4f, size * 0.16f, size * 0.4f);
                break;

            case BUFF_DEFENSE:
                shapeRenderer.setColor(0.5f, 0.5f, 0.8f, 0.9f);
                float[] shieldX = {cx, cx - size * 0.35f, cx - size * 0.35f, cx, cx + size * 0.35f, cx + size * 0.35f};
                float[] shieldY = {cy + size * 0.4f, cy + size * 0.2f, cy - size * 0.2f, cy - size * 0.4f, cy - size * 0.2f, cy + size * 0.2f};
                for (int i = 0; i < 5; i++) {
                    shapeRenderer.triangle(cx, cy, shieldX[i], shieldY[i], shieldX[i+1], shieldY[i+1]);
                }
                break;

            case SHIELD:
                shapeRenderer.setColor(0.3f, 0.8f, 1f, 0.9f);
                shapeRenderer.triangle(
                    cx, cy + size * 0.4f,
                    cx - size * 0.35f, cy,
                    cx, cy
                );
                shapeRenderer.triangle(
                    cx, cy + size * 0.4f,
                    cx, cy,
                    cx + size * 0.35f, cy
                );
                shapeRenderer.triangle(
                    cx, cy - size * 0.4f,
                    cx - size * 0.35f, cy,
                    cx, cy
                );
                shapeRenderer.triangle(
                    cx, cy - size * 0.4f,
                    cx, cy,
                    cx + size * 0.35f, cy
                );
                break;

            case CUSTOM:
            default:
                shapeRenderer.setColor(0.8f, 0.8f, 0.2f, 0.9f);
                shapeRenderer.circle(cx, cy + size * 0.15f, size * 0.15f);
                shapeRenderer.rect(cx - size * 0.1f, cy - size * 0.35f, size * 0.2f, size * 0.15f);
                break;
        }
    }

    /**
     * Render symbols and duration text on status effect icons.
     */
    private void renderEffectSymbols(Iterable<Entity> entities, int originX, int originY,
                                     SpriteBatch batch, BitmapFont font) {
        if (batch == null || font == null) return;

        try {
            batch.begin();
            font.getData().setScale(TEXT_SCALE);

            for (Entity entity : entities) {
                PositionComponent pos = entity.getComponent(PositionComponent.class);
                StatusComponent status = entity.getComponent(StatusComponent.class);

                if (pos == null || status == null || status.statusEffects.isEmpty()) continue;

                float baseX = originX + pos.x * cellSize + cellSize * 0.5f;
                float baseY = originY + pos.y * cellSize + cellSize + 4;

                renderEffectTextForUnit(status.statusEffects, baseX, baseY, batch, font);
            }

            font.getData().setScale(1.0f);
            batch.end();
        } catch (Exception e) {
            LOGGER.warning("Error rendering effect text: " + e.getMessage());
            font.getData().setScale(1.0f);
            try {
                batch.end();
            } catch (Exception e2) {
                LOGGER.warning("Error ending batch after exception: " + e2.getMessage());
            }
        }
    }

    /**
     * Render text (duration) for a unit's effects.
     */
    private void renderEffectTextForUnit(List<StatusEffect> effects, float baseX, float baseY,
                                         SpriteBatch batch, BitmapFont font) {
        int iconCount = Math.min(effects.size(), 5);
        float totalWidth = iconCount * (ICON_SIZE + ICON_SPACING) - ICON_SPACING;
        float startX = baseX - totalWidth * 0.5f;

        font.setColor(textColor);

        for (int i = 0; i < iconCount; i++) {
            StatusEffect effect = effects.get(i);
            float iconX = startX + i * (ICON_SIZE + ICON_SPACING);

            if (effect.getDuration() > 0) {
                String durationText = String.valueOf(effect.getDuration());
                float durationX = iconX + ICON_SIZE - 7f;
                float durationY = baseY + 4f;

                font.setColor(0f, 0f, 0f, 0.8f);
                font.getData().setScale(TEXT_SCALE * 0.8f);
                font.draw(batch, durationText, durationX + 0.5f, durationY + 0.5f);

                font.setColor(textColor);
                font.draw(batch, durationText, durationX, durationY);
                font.getData().setScale(TEXT_SCALE);
            }
        }
    }

    /**
     * Get the color for a status effect type.
     */
    private Color getEffectColor(StatusEffectType type) {
        if (type == null) return neutralColor;

        EffectDisplayInfo info = EFFECT_DISPLAY.get(type);
        if (info == null) return neutralColor;

        if (info.isBuff == null) return neutralColor;
        return info.isBuff ? buffColor : debuffColor;
    }

    public void dispose() {
        try {
            shapeRenderer.dispose();
        } catch (Exception e) {
            LOGGER.warning("Error disposing shape renderer: " + e.getMessage());
        }
    }
}

