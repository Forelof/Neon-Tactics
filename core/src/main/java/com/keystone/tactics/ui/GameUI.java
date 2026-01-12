package com.keystone.tactics.ui;

import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.keystone.tactics.components.*;
import com.keystone.tactics.interfaces.Ability;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.systems.ScoringSystem;
import com.keystone.tactics.systems.WaveSpawner;

import java.util.List;

/**
 * Core UI renderer for the tactical combat game.
 * Displays HP/AP indicators, turn order, score, wave counter, and ability icons.
 * Follows the neon aesthetic with clear, readable information.
 */
public class GameUI {
    private final GameState gameState;
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final ShapeRenderer shapeRenderer;

    private final Color bgPanel = new Color(0.1f, 0.12f, 0.15f, 0.85f);
    private final Color accentCyan = new Color(0f, 1f, 1f, 1f);
    private final Color accentYellow = new Color(1f, 0.9f, 0.2f, 1f);
    private final Color textWhite = new Color(1f, 1f, 1f, 1f);
    private final Color hpGreen = new Color(0.2f, 0.9f, 0.3f, 1f);
    private final Color hpRed = new Color(0.9f, 0.2f, 0.2f, 1f);
    private final Color apBlue = new Color(0.3f, 0.6f, 1f, 1f);
    private final Color enemyRed = new Color(0.9f, 0.15f, 0.15f, 1f);

    private Entity selectedEntity;
    private WaveSpawner waveSpawner;

    public GameUI(GameState gameState, SpriteBatch batch, BitmapFont font) {
        this.gameState = gameState;
        this.batch = batch;
        this.font = font;
        this.shapeRenderer = new ShapeRenderer();
    }

    public void setSelectedEntity(Entity entity) {
        this.selectedEntity = entity;
    }

    public void setWaveSpawner(WaveSpawner spawner) {
        this.waveSpawner = spawner;
    }

    /**
     * Render the complete UI. Call this after rendering the game world.
     */
    public void render() {
        int screenWidth = Gdx.graphics.getWidth();
        int screenHeight = Gdx.graphics.getHeight();

        shapeRenderer.getProjectionMatrix().setToOrtho2D(0, 0, screenWidth, screenHeight);
        shapeRenderer.updateMatrices();
        batch.getProjectionMatrix().setToOrtho2D(0, 0, screenWidth, screenHeight);


        renderTopBar(screenWidth, screenHeight);
        renderSquadPanel(screenHeight);
        renderSelectedUnitPanel(screenWidth, screenHeight);
        renderControlHints(screenWidth);
    }

    /**
     * Render top bar with wave, score, and turn info
     */
    private void renderTopBar(int screenWidth, int screenHeight) {
        int barHeight = 60;
        int y = screenHeight - barHeight;

        drawPanel(0, y, screenWidth, barHeight);

        batch.begin();
        font.setColor(accentCyan);

        if (waveSpawner != null) {
            String waveText = "WAVE " + waveSpawner.getCurrentWave();
            font.draw(batch, waveText, 20, screenHeight - 15);

            String enemyText = "Enemies: " + waveSpawner.getRemainingEnemyCount();
            font.setColor(textWhite);
            font.draw(batch, enemyText, 20, screenHeight - 35);
        }

        if (gameState.getEngine() != null) {
            ScoringSystem scoringSystem = gameState.getEngine().getSystem(ScoringSystem.class);
            if (scoringSystem != null) {
                int score = scoringSystem.getTotalScore();
                int combo = scoringSystem.getCurrentCombo();

                String scoreText = "SCORE: " + score;
                float scoreX = screenWidth / 2f - 50;
                font.setColor(accentYellow);
                font.draw(batch, scoreText, scoreX, screenHeight - 15);

                if (combo > 0) {
                    String comboText = "COMBO x" + combo;
                    font.setColor(accentCyan);
                    font.draw(batch, comboText, scoreX, screenHeight - 35);
                }
            }
        }

        String turnText = "Turn " + gameState.getTurnNumber();
        String phaseText = gameState.isPlayerTurn() ? "PLAYER PHASE" : "ENEMY PHASE";
        Color turnColor = gameState.isPlayerTurn() ? accentCyan : enemyRed;

        float turnX = screenWidth - 200;
        font.setColor(turnColor);
        font.draw(batch, turnText, turnX, screenHeight - 15);
        font.draw(batch, phaseText, turnX, screenHeight - 35);

        batch.end();
    }

    /**
     * Render squad panel showing all player units with HP/AP bars
     */
    private void renderSquadPanel(int screenHeight) {
        List<Entity> playerUnits = gameState.getUnitsByFaction(FactionComponent.Faction.PLAYER);
        if (playerUnits.isEmpty()) return;

        int panelWidth = 250;
        int panelHeight = Math.min(300, playerUnits.size() * 60 + 40);
        int x = 10;
        int y = screenHeight - 80 - panelHeight;

        drawPanel(x, y, panelWidth, panelHeight);

        batch.begin();
        font.setColor(accentCyan);
        font.draw(batch, "YOUR SQUAD", x + 10, y + panelHeight - 10);
        batch.end();

        int unitY = y + panelHeight - 40;
        for (Entity unit : playerUnits) {
            renderUnitEntry(unit, x + 10, unitY, panelWidth - 20);
            unitY -= 60;
        }
    }

    /**
     * Render detailed selected unit panel with abilities
     */
    private void renderSelectedUnitPanel(int screenWidth, int screenHeight) {
        if (selectedEntity == null) return;

        FactionComponent fc = selectedEntity.getComponent(FactionComponent.class);
        if (fc == null || fc.faction != FactionComponent.Faction.PLAYER) return;

        int panelWidth = 300;
        int panelHeight = 280;
        int x = screenWidth - panelWidth - 10;
        int y = screenHeight - 80 - panelHeight;

        drawPanel(x, y, panelWidth, panelHeight);

        batch.begin();
        font.getData().setScale(1.0f);
        font.setColor(accentYellow);
        font.getData().setScale(1.1f);
        font.draw(batch, "SELECTED UNIT", x + 10, y + panelHeight - 12);
        font.getData().setScale(1.0f);

        RoleComponent rc = selectedEntity.getComponent(RoleComponent.class);
        StatsComponent sc = selectedEntity.getComponent(StatsComponent.class);
        PositionComponent pc = selectedEntity.getComponent(PositionComponent.class);

        font.setColor(textWhite);
        if (rc != null) {
            font.getData().setScale(1.05f);
            font.draw(batch, rc.role.getDisplayName(), x + 10, y + panelHeight - 38);
            font.getData().setScale(1.0f);
        }
        if (pc != null) {
            font.draw(batch, "Position: (" + pc.x + ", " + pc.y + ")", x + 10, y + panelHeight - 60);
        }

        batch.end();

        if (sc != null) {
            renderStatBars(sc, x + 10, y + panelHeight - 95, panelWidth - 20);
        }

        AbilityComponent ac = selectedEntity.getComponent(AbilityComponent.class);
        if (ac != null && ac.abilities != null) {
            renderAbilityIcons(ac.abilities, x + 10, y + 75);
        }
    }

    /**
     * Render a single unit entry with HP/AP indicators
     */
    private void renderUnitEntry(Entity unit, int x, int y, int width) {
        RoleComponent rc = unit.getComponent(RoleComponent.class);
        StatsComponent sc = unit.getComponent(StatsComponent.class);

        batch.begin();
        font.setColor(textWhite);

        if (rc != null) {
            font.draw(batch, rc.role.getDisplayName(), x, y + 5);
        }

        if (sc != null && sc.hasAttacked) {
            font.setColor(enemyRed);
            font.draw(batch, "[ACTED]", x + 100, y + 5);
        }

        batch.end();

        if (sc != null) {
            renderStatBars(sc, x, y - 30, width);
        }
    }

    /**
     * Render HP and AP bars for a unit
     */
    private void renderStatBars(StatsComponent stats, int x, int y, int width) {
        int barHeight = 16;
        int spacing = 6;

        float hpPercent = (float) stats.hp / stats.maxHP;
        Color hpColor = hpPercent > 0.5f ? hpGreen : hpRed;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.2f, 0.2f, 0.2f, 0.8f);
        shapeRenderer.rect(x, y, width, barHeight);
        shapeRenderer.setColor(hpColor);
        shapeRenderer.rect(x, y, width * hpPercent, barHeight);
        shapeRenderer.end();

        batch.begin();
        font.getData().setScale(1.0f);
        font.setColor(textWhite);
        font.getData().setScale(0.85f);
        font.draw(batch, "HP: " + stats.hp + "/" + stats.maxHP, x + 5, y + barHeight - 3);
        font.getData().setScale(1.0f);
        batch.end();

        float apPercent = (float) stats.currentAP / stats.maxAP;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.2f, 0.2f, 0.2f, 0.8f);
        shapeRenderer.rect(x, y - barHeight - spacing, width, barHeight);
        shapeRenderer.setColor(apBlue);
        shapeRenderer.rect(x, y - barHeight - spacing, width * apPercent, barHeight);
        shapeRenderer.end();

        batch.begin();
        font.getData().setScale(1.0f);
        font.setColor(textWhite);
        font.getData().setScale(0.85f);
        font.draw(batch, "AP: " + stats.currentAP + "/" + stats.maxAP, x + 5, y - spacing - 3);
        font.getData().setScale(1.0f);
        batch.end();
    }

    /**
     * Render ability icons as placeholder shapes with hotkey indicators
     */
    private void renderAbilityIcons(List<Ability> abilities, int x, int y) {
        int iconSize = 44;
        int spacing = 25;
        int startX = x;

        batch.begin();
        font.getData().setScale(1.0f);
        font.setColor(accentCyan);
        font.getData().setScale(1.0f);
        font.draw(batch, "ABILITIES:", x, y + iconSize + 30);
        font.getData().setScale(1.0f);
        batch.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        for (int i = 0; i < Math.min(abilities.size(), 3); i++) {
            var ability = abilities.get(i);
            if (ability == null) continue;

            int iconX = startX + i * (iconSize + spacing);
            int iconY = y;

            shapeRenderer.setColor(0.2f, 0.2f, 0.3f, 0.9f);
            shapeRenderer.rect(iconX, iconY, iconSize, iconSize);

            boolean canUse = ability.canUse(selectedEntity, gameState);
            shapeRenderer.setColor(canUse ? accentCyan : new Color(0.4f, 0.4f, 0.4f, 1f));
            int borderWidth = 2;
            shapeRenderer.rect(iconX, iconY, iconSize, borderWidth);
            shapeRenderer.rect(iconX, iconY + iconSize - borderWidth, iconSize, borderWidth);
            shapeRenderer.rect(iconX, iconY, borderWidth, iconSize);
            shapeRenderer.rect(iconX + iconSize - borderWidth, iconY, borderWidth, iconSize);

            shapeRenderer.setColor(accentYellow.r * 0.6f, accentYellow.g * 0.6f, accentYellow.b * 0.6f, 0.8f);
            switch (i) {
                case 0 ->
                    shapeRenderer.circle(iconX + iconSize / 2f, iconY + iconSize / 2f, iconSize / 4.5f);
                case 1 ->
                    shapeRenderer.rect(iconX + iconSize / 4f, iconY + iconSize / 4f, iconSize / 2f, iconSize / 2f);
                default -> {
                    float cx = iconX + iconSize / 2f;
                    float cy = iconY + iconSize / 2f;
                    float radius = iconSize / 3.5f;
                    shapeRenderer.triangle(
                        cx, cy + radius,
                        cx - radius, cy - radius / 2f,
                        cx + radius, cy - radius / 2f
                    );
                }
            }
        }

        shapeRenderer.end();

        batch.begin();
        font.getData().setScale(1.0f);
        font.setColor(textWhite);
        font.getData().setScale(0.85f);
        for (int i = 0; i < Math.min(abilities.size(), 3); i++) {
            int iconX = startX + i * (iconSize + spacing);
            String hotkey = "[" + (i + 1) + "]";
            GlyphLayout layout = new GlyphLayout();
            layout.setText(font, hotkey);
            float hotkeyX = iconX + (iconSize - layout.width) / 2f;
            font.draw(batch, hotkey, hotkeyX, y + iconSize + 15);
        }
        font.getData().setScale(1.0f);

        font.setColor(0.85f, 0.85f, 0.85f, 1f);
        font.getData().setScale(0.8f);

        for (int i = 0; i < Math.min(abilities.size(), 3); i++) {
            var ability = abilities.get(i);
            if (ability == null) continue;

            int iconX = startX + i * (iconSize + spacing);
            String name = ability.name();

            GlyphLayout layout = new GlyphLayout();
            layout.setText(font, name);

            float maxWidth = iconSize + 8;

            if (layout.width > maxWidth) {
                String line1 = "";
                String line2 = "";

                int spaceIndex = -1;
                for (int j = name.length() / 2; j < name.length(); j++) {
                    if (name.charAt(j) == ' ') {
                        spaceIndex = j;
                        break;
                    }
                }

                if (spaceIndex > 0 && spaceIndex < name.length() - 1) {
                    line1 = name.substring(0, spaceIndex);
                    line2 = name.substring(spaceIndex + 1);
                } else {
                    int splitPoint = Math.max(4, name.length() / 2);
                    line1 = name.substring(0, splitPoint);
                    line2 = name.substring(splitPoint);
                }

                layout.setText(font, line1);
                if (layout.width > maxWidth) {
                    while (line1.length() > 1) {
                        line1 = line1.substring(0, line1.length() - 1);
                        layout.setText(font, line1 + "..");
                        if (layout.width <= maxWidth) {
                            line1 = line1 + "..";
                            break;
                        }
                    }
                }

                layout.setText(font, line2);
                if (layout.width > maxWidth) {
                    while (line2.length() > 1) {
                        line2 = line2.substring(0, line2.length() - 1);
                        layout.setText(font, line2 + "..");
                        if (layout.width <= maxWidth) {
                            line2 = line2 + "..";
                            break;
                        }
                    }
                }

                layout.setText(font, line1);
                float textX1 = iconX + (iconSize - layout.width) / 2f;
                font.draw(batch, line1, textX1, y - 6);

                layout.setText(font, line2);
                float textX2 = iconX + (iconSize - layout.width) / 2f;
                font.draw(batch, line2, textX2, y - 20);
            } else {
                float textX = iconX + (iconSize - layout.width) / 2f;
                font.draw(batch, name, textX, y - 10);
            }
        }

        font.getData().setScale(1.0f);
        batch.end();
    }

    /**
     * Render control hints at the bottom of the screen
     */
    private void renderControlHints(int screenWidth) {
        int panelHeight = 30;
        int y = 0;

        drawPanel(0, y, screenWidth, panelHeight);

        batch.begin();
        font.setColor(textWhite);
        String hints = "SPACE: End Turn  |  ESC: Settings  |  TAB: Deselect  |  1/2/3: Use Ability  |  Click: Move/Select";
        float textWidth = hints.length() * 7;
        font.draw(batch, hints, screenWidth / 2f - textWidth / 2f, y + 18);
        batch.end();
    }

    /**
     * Draw a semi-transparent panel
     */
    private void drawPanel(int x, int y, int width, int height) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(bgPanel);
        shapeRenderer.rect(x, y, width, height);
        shapeRenderer.end();
    }

    public void dispose() {
        if (shapeRenderer != null) {
            try {
                shapeRenderer.dispose();
            } catch (Exception _) {
                // Already disposed or failed - ignore
            }
        }
    }
}

