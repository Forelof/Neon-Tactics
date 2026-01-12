package com.keystone.tactics.rendering;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.keystone.tactics.components.*;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.grids.SimpleGrid;
import com.keystone.tactics.grids.Tile;
import com.badlogic.gdx.Gdx;

import java.util.function.BiConsumer;

/**
 * Simple unit renderer: draws unit positions from ECS PositionComponent on the grid as circles
 * and displays HP/AP text using StatsComponent when available. This renderer is ECS-first and
 * does not read domain model `Unit` data.
 */
public class UnitRenderer {
    private final GameState state;
    private final int cellSize;
    private final GridRenderer gridRenderer;
    private final ShapeProxy shapes;

    private final BiConsumer<SpriteBatch, BitmapFont> textDrawer;

    private final Color playerColor = new Color(0.1f, 0.6f, 0.2f, 1f);
    private final Color enemyColor = new Color(0.7f, 0.15f, 0.15f, 1f);
    private final Color outlineColor = new Color(1f, 0.9f, 0.2f, 1f);
    private final Color hpColor = new Color(1f, 1f, 1f, 1f);

    public UnitRenderer(GameState state, int cellSize, GridRenderer gridRenderer) {
        this(state, cellSize, gridRenderer, (Gdx.gl != null) ? new ShapeRendererProxy(new ShapeRenderer()) : null, null);
    }

    /** Test-friendly constructor: inject ShapeRenderer and a text-drawer to avoid GL/SpriteBatch in tests */
    public UnitRenderer(GameState state, int cellSize, GridRenderer gridRenderer, ShapeProxy shapes, BiConsumer<SpriteBatch, BitmapFont> textDrawer) {
        this.state = state;
        this.cellSize = cellSize;
        this.gridRenderer = gridRenderer;
        this.shapes = shapes;
        this.textDrawer = textDrawer;
    }

    /**
     * Render units. Call after grid tiles have been rendered. This method will use the provided
     * SpriteBatch and BitmapFont for drawing text (HP/AP) and ShapeRenderer for shapes.
     *
     * @param batch SpriteBatch used for text drawing (must not be active when called)
     * @param font BitmapFont used for HP/AP text
     * @param selectedX selected tile X (or -1)
     * @param selectedY selected tile Y (or -1)
     */
    public void render(SpriteBatch batch, BitmapFont font, int selectedX, int selectedY) {
        if (state == null) return;

        if (Gdx.graphics != null) {
            if (batch != null) {
                batch.getProjectionMatrix().setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            }
            if (shapes != null) {
                shapes.getProjectionMatrix().setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
                shapes.updateMatrices();
            }
        }

        if (shapes != null) {
            renderHealthKits();
        }

        renderUnitSprites(batch);

        if (shapes != null) {
            renderUnitShapes();
            renderSelectionOutline(selectedX, selectedY);
        }

        renderUnitText(batch, font);
    }

    /**
     * Render unit sprites from SpriteComponent if available.
     * Units with sprites will be drawn centered in their grid cell.
     */
    private void renderUnitSprites(SpriteBatch batch) {
        if (batch == null || state == null) return;
        var engine = state.getEngine();
        if (engine == null) return;

        try {
            batch.begin();
            float cs = cellSize;
            int originX = gridRenderer != null ? gridRenderer.getOriginX() : 0;
            int originY = gridRenderer != null ? gridRenderer.getOriginY() : 0;

            var ents = engine.getEntitiesFor(Family.all(
                    PositionComponent.class,
                    SpriteComponent.class)
                    .get());

            for (Entity ent : ents) {
                if (ent == null) continue;
                var pc = ent.getComponent(PositionComponent.class);
                var sc = ent.getComponent(SpriteComponent.class);
                if (pc == null || sc == null || sc.texture == null) continue;

                float spriteX = originX + pc.x * cs + (cs - 32) * 0.5f;
                float spriteY = originY + pc.y * cs + (cs - 32) * 0.5f;

                batch.draw(sc.texture, spriteX, spriteY);
            }
            batch.end();
        } catch (Exception _) {
            // Recover from rendering errors
            try {
                batch.end();
            } catch (Exception _) {
                // Already ended or failed
            }
        }
    }

    private void renderUnitShapes() {
        if (shapes == null || state == null) return;
        var engine = state.getEngine();
        if (engine == null) return;

        try {
            shapes.begin(ShapeType.Filled);
            float cs = cellSize;
            int originX = gridRenderer != null ? gridRenderer.getOriginX() : 0;
            int originY = gridRenderer != null ? gridRenderer.getOriginY() : 0;
            var ents = engine.getEntitiesFor(Family.all(
                    PositionComponent.class,
                    FactionComponent.class)
                    .get());
            for (Entity ent : ents) {
                if (ent == null) continue;

                var spriteComp = ent.getComponent(SpriteComponent.class);
                if (spriteComp != null && spriteComp.texture != null) {
                    continue;
                }

                var pc = ent.getComponent(PositionComponent.class);
                var fc = ent.getComponent(FactionComponent.class);
                var colorComp = ent.getComponent(ColorComponent.class);
                if (pc == null) continue;

                Color color;
                if (colorComp != null && colorComp.color != null) {
                    color = colorComp.color;
                } else if (fc != null && fc.faction == FactionComponent.Faction.ENEMY) {
                    color = enemyColor;
                } else {
                    color = playerColor;
                }

                shapes.setColor(color);
                float cx = originX + pc.x * cs + cs * 0.5f;
                float cy = originY + pc.y * cs + cs * 0.5f;
                float radius = cs * 0.32f;
                shapes.circle(cx, cy, radius);
            }
            shapes.end();
        } catch (Exception _) {
            // Recover from rendering errors
            try {
                shapes.end();
            } catch (Exception _) {
                // Already ended or failed
            }
        }
    }

    private void renderSelectionOutline(int selectedX, int selectedY) {
        if (shapes == null) return;
        if (selectedX < 0 || selectedY < 0) return;
        try {
            shapes.begin(ShapeType.Line);
            shapes.setColor(outlineColor);
            float cs = cellSize;
            int originX = gridRenderer != null ? gridRenderer.getOriginX() : 0;
            int originY = gridRenderer != null ? gridRenderer.getOriginY() : 0;
            float cx = originX + selectedX * cs + cs * 0.5f;
            float cy = originY + selectedY * cs + cs * 0.5f;
            shapes.circle(cx, cy, cs * 0.52f);
            shapes.end();
        } catch (Exception _) {
            // Recover from rendering errors
            try {
                shapes.end();
            } catch (Exception _) {
                // Already ended or failed
            }
        }
    }

    private void renderUnitText(SpriteBatch batch, BitmapFont font) {
        if (state == null) return;
        var engine = state.getEngine();
        if (engine == null) return;

        if (textDrawer != null) {
            try {
                textDrawer.accept(batch, font);
            } catch (Exception _) {
                // Test hook failed - ignore
            }
            return;
        }

        if (batch != null && font != null) {
            try {
                batch.begin();
                font.setColor(hpColor);
                float cs = cellSize;
                int originX = gridRenderer != null ? gridRenderer.getOriginX() : 0;
                int originY = gridRenderer != null ? gridRenderer.getOriginY() : 0;
                var ents = engine.getEntitiesFor(com.badlogic.ashley.core.Family.all(
                        PositionComponent.class,
                        StatsComponent.class,
                        FactionComponent.class)
                        .get());
                for (com.badlogic.ashley.core.Entity ent : ents) {
                    if (ent == null) continue;

                    var fc = ent.getComponent(FactionComponent.class);
                    if (fc != null && fc.faction == FactionComponent.Faction.PLAYER) {
                        continue;
                    }

                    var pc = ent.getComponent(PositionComponent.class);
                    var sc = ent.getComponent(StatsComponent.class);
                    if (pc == null || sc == null) continue;
                    String text = "HP:" + sc.hp + " AP:" + sc.currentAP;
                    float px = originX + pc.x * cs;
                    float py = originY + pc.y * cs + cs + 6;
                    font.draw(batch, text, px + 4, py + font.getCapHeight());
                }
                batch.end();
            } catch (Exception _) {
                // Recover from rendering errors
                try {
                    batch.end();
                } catch (Exception _) {
                    // Already ended or failed
                }
            }
        }
    }

    /**
     * Render health kit pickups as green crosses on the grid.
     */
    private void renderHealthKits() {
        if (shapes == null || state == null) return;
        var engine = state.getEngine();
        if (engine == null) return;

        try {
            shapes.begin(ShapeType.Filled);
            float cs = cellSize;
            int originX = gridRenderer != null ? gridRenderer.getOriginX() : 0;
            int originY = gridRenderer != null ? gridRenderer.getOriginY() : 0;

            var healthKits = engine.getEntitiesFor(Family.all(
                    PositionComponent.class,
                    HealthKitComponent.class)
                    .get());

            for (Entity ent : healthKits) {
                if (ent == null) continue;
                var pc = ent.getComponent(PositionComponent.class);
                var cc = ent.getComponent(ColorComponent.class);
                if (pc == null) continue;

                Color kitColor = cc != null && cc.color != null ? cc.color : new Color(0f, 1f, 0.3f, 1f);
                shapes.setColor(kitColor);

                float centerX = originX + pc.x * cs + cs / 2f;
                float centerY = originY + pc.y * cs + cs / 2f;
                float crossSize = cs * 0.4f;
                float thickness = cs * 0.12f;

                shapes.rect(centerX - crossSize / 2f, centerY - thickness / 2f, crossSize, thickness);
                shapes.rect(centerX - thickness / 2f, centerY - crossSize / 2f, thickness, crossSize);
            }

            shapes.end();
        } catch (Exception _) {
            // Recover from rendering errors
            try {
                shapes.end();
            } catch (Exception _) {
                // Already ended or failed
            }
        }
    }

    public void dispose() {
        if (shapes != null) {
            try {
                shapes.dispose();
            } catch (Exception _) {
                // Dispose failed - ignore
            }
        }
    }
}
