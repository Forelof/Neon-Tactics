package com.keystone.tactics.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.keystone.tactics.components.ScoreComponent;

import static com.badlogic.gdx.graphics.GL20.*;

/**
 * UI for Game Over screen.
 * Displays final score, high score, and restart button.
 * Follows the neon aesthetic with clear information display.
 * Now viewport-aware for consistent scaling across different window sizes.
 */
public class GameOverUI {
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final ShapeRenderer shapeRenderer;

    private final float virtualWidth = 1280f;
    private final float virtualHeight = 720f;

    private final Color bgDark = new Color(0.05f, 0.05f, 0.05f, 0.95f);
    private final Color panelBg = new Color(0.1f, 0.12f, 0.15f, 0.95f);
    private final Color accentCyan = new Color(0f, 1f, 1f, 1f); // #00FFFF
    private final Color accentRed = new Color(1f, 0.2f, 0.2f, 1f); // Red for game over
    private final Color accentYellow = new Color(1f, 0.9f, 0.2f, 1f);
    private final Color textWhite = new Color(1f, 1f, 1f, 1f);
    private final Color buttonBg = new Color(0.15f, 0.15f, 0.2f, 1f);
    private final Color buttonHover = new Color(0f, 1f, 1f, 0.4f);

    private ScoreComponent scoreData;
    private int highScore;
    private int currentWave;
    private boolean isNewHighScore;

    private boolean restartButtonHovered = false;

    private int restartButtonX, restartButtonY, restartButtonWidth, restartButtonHeight;

    public GameOverUI(SpriteBatch batch, BitmapFont font) {
        this.batch = batch;
        this.font = font;
        this.shapeRenderer = new ShapeRenderer();
        this.highScore = 0;
    }

    /**
     * Set the game over data to display.
     */
    public void setGameOverData(ScoreComponent scoreData, int currentWave, int highScore) {
        this.scoreData = scoreData;
        this.currentWave = currentWave;
        this.highScore = highScore;
        this.isNewHighScore = scoreData != null && scoreData.totalScore > highScore;
    }

    /**
     * Update hover state based on mouse position (in viewport coordinates).
     * Returns true if restart button is hovered.
     */
    public void updateHover(float mouseX, float mouseY) {
        restartButtonHovered = mouseX >= restartButtonX &&
                               mouseX <= restartButtonX + restartButtonWidth &&
                               mouseY >= restartButtonY &&
                               mouseY <= restartButtonY + restartButtonHeight;

    }

    /**
     * Check if restart button was clicked (in viewport coordinates).
     */
    public boolean isRestartClicked(float mouseX, float mouseY) {
        updateHover(mouseX, mouseY);
        return restartButtonHovered;
    }

    /**
     * Render the game over screen.
     */
    public void render() {
        if (scoreData == null) {
            return;
        }

        try {
            if (batch == null || font == null) {
                return;
            }
        } catch (Exception _) {
            return;
        }

        try {
            renderGameOverScreen();
        } catch (Exception _) {
            // Catch any rendering errors (e.g., after disposal during restart)
            // This prevents crashes but doesn't spam logs since it's expected during restarts
        }
    }

    /**
     * Internal method to render the game over screen content
     */
    private void renderGameOverScreen() {
        shapeRenderer.setProjectionMatrix(batch.getProjectionMatrix());

        Gdx.gl.glEnable(GL_BLEND);
        Gdx.gl.glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(bgDark);
        shapeRenderer.rect(0, 0, virtualWidth, virtualHeight);
        shapeRenderer.end();

        int panelWidth = 600;
        int panelHeight = 500;
        int panelX = (int)((virtualWidth - panelWidth) / 2);
        int panelY = (int)((virtualHeight - panelHeight) / 2);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(panelBg);
        shapeRenderer.rect(panelX, panelY, panelWidth, panelHeight);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(accentRed);
        Gdx.gl.glLineWidth(3);
        shapeRenderer.rect(panelX, panelY, panelWidth, panelHeight);
        shapeRenderer.end();
        Gdx.gl.glLineWidth(1);

        restartButtonWidth = 200;
        restartButtonHeight = 50;
        restartButtonX = (int)((virtualWidth - restartButtonWidth) / 2);
        restartButtonY = panelY + 60;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(restartButtonHovered ? buttonHover : buttonBg);
        shapeRenderer.rect(restartButtonX, restartButtonY, restartButtonWidth, restartButtonHeight);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(accentCyan);
        Gdx.gl.glLineWidth(2);
        shapeRenderer.rect(restartButtonX, restartButtonY, restartButtonWidth, restartButtonHeight);
        shapeRenderer.end();
        Gdx.gl.glLineWidth(1);

        Gdx.gl.glDisable(GL_BLEND);

        if (batch.isDrawing()) {
            batch.end();
        }
        batch.begin();

        try {
            int centerX = (int)(virtualWidth / 2);
            int textY = panelY + panelHeight - 40;

            font.setColor(accentRed);
            font.getData().setScale(2.5f);
            String gameOverText = "GAME OVER";
            var layout = new GlyphLayout(font, gameOverText);
            font.draw(batch, gameOverText, centerX - layout.width / 2, textY);
            font.getData().setScale(1.0f);

            textY -= 80;

            font.setColor(textWhite);
            font.getData().setScale(1.3f);
            String waveText = "Wave Reached: " + currentWave;
            layout.setText(font, waveText);
            font.draw(batch, waveText, centerX - layout.width / 2, textY);
            font.getData().setScale(1.0f);

            textY -= 50;

            font.setColor(accentYellow);
            font.getData().setScale(1.8f);
            String scoreText = "Final Score: " + scoreData.totalScore;
            layout.setText(font, scoreText);
            font.draw(batch, scoreText, centerX - layout.width / 2, textY);
            font.getData().setScale(1.0f);

            textY -= 50;

            if (isNewHighScore) {
                font.setColor(accentCyan);
                font.getData().setScale(1.5f);
                String newHighScoreText = "NEW HIGH SCORE!";
                layout.setText(font, newHighScoreText);
                font.draw(batch, newHighScoreText, centerX - layout.width / 2, textY);
                font.getData().setScale(1.0f);
            } else {
                font.setColor(textWhite);
                font.getData().setScale(1.2f);
                String highScoreText = "High Score: " + highScore;
                layout.setText(font, highScoreText);
                font.draw(batch, highScoreText, centerX - layout.width / 2, textY);
                font.getData().setScale(1.0f);
            }

            textY -= 60;

            font.setColor(textWhite);
            font.getData().setScale(1.0f);

            String killsText = "Total Kills: " + scoreData.totalKills;
            layout.setText(font, killsText);
            font.draw(batch, killsText, centerX - layout.width / 2, textY);

            textY -= 30;

            String maxComboText = "Max Combo: " + scoreData.maxCombo + "x";
            layout.setText(font, maxComboText);
            font.draw(batch, maxComboText, centerX - layout.width / 2, textY);

            font.setColor(restartButtonHovered ? accentCyan : textWhite);
            font.getData().setScale(1.3f);
            String restartText = "RESTART";
            layout.setText(font, restartText);
            font.draw(batch, restartText,
                     restartButtonX + restartButtonWidth / 2 - layout.width / 2,
                     restartButtonY + restartButtonHeight / 2 + layout.height / 2);
            font.getData().setScale(1.0f);

            font.setColor(textWhite);
            font.getData().setScale(0.9f);
            String instructionsText = "Press R to restart or click the button above";
            layout.setText(font, instructionsText);
            font.draw(batch, instructionsText, centerX - layout.width / 2, panelY + 25);
            font.getData().setScale(1.0f);
        } finally {
            batch.end();
        }
    }

    /**
     * Clean up resources.
     */
    public void dispose() {
        try {
            shapeRenderer.dispose();
        } catch (Exception _) {
            // Already disposed or failed - ignore
        }
    }
}

