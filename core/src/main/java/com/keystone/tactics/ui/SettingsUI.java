package com.keystone.tactics.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.keystone.tactics.audio.AudioManager;

/**
 * Settings/Options UI for controlling game settings like volume.
 * Displays a simple overlay with volume slider and controls.
 * Now viewport-aware for consistent scaling across different window sizes.
 * Supports in-game quit button with confirmation prompt.
 */
public class SettingsUI {
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final ShapeRenderer shapeRenderer;
    private final AudioManager audioManager;
    private final GlyphLayout layout;

    private float virtualWidth = 1280f;
    private float virtualHeight = 720f;

    private final Color bgDark = new Color(0.05f, 0.05f, 0.05f, 0.95f);
    private final Color panelBg = new Color(0.1f, 0.12f, 0.15f, 0.95f);
    private final Color accentCyan = new Color(0f, 1f, 1f, 1f); // #00FFFF
    private final Color accentYellow = new Color(1f, 0.9f, 0.2f, 1f);
    private final Color accentRed = new Color(1f, 0.2f, 0.2f, 1f); // Red for quit button
    private final Color textWhite = new Color(1f, 1f, 1f, 1f);
    private final Color textGray = new Color(0.6f, 0.6f, 0.6f, 1f);
    private final Color sliderBg = new Color(0.2f, 0.2f, 0.2f, 1f);
    private final Color sliderFill = new Color(0f, 1f, 1f, 1f);
    private final Color buttonBg = new Color(0.15f, 0.15f, 0.2f, 1f);
    private final Color buttonHover = new Color(1f, 0.2f, 0.2f, 0.4f);

    private boolean isDraggingSfxSlider = false;
    private boolean isDraggingMusicSlider = false;
    private int sfxSliderHoverState = 0; // 0 = none, 1 = hovering
    private int musicSliderHoverState = 0; // 0 = none, 1 = hovering

    private boolean isInGame = false;
    private boolean showingQuitConfirmation = false;
    private boolean quitButtonHovered = false;
    private boolean confirmYesHovered = false;
    private boolean confirmNoHovered = false;
    private QuitCallback quitCallback = null;

    private static final int PANEL_WIDTH = 400;
    private static final int PANEL_HEIGHT = 380;
    private static final int SLIDER_WIDTH = 300;
    private static final int SLIDER_HEIGHT = 20;
    private static final int BUTTON_WIDTH = 150;
    private static final int BUTTON_HEIGHT = 40;

    /**
     * Callback interface for quit action.
     */
    public interface QuitCallback {
        void onQuitToMainMenu();
    }

    public SettingsUI(SpriteBatch batch, BitmapFont font, AudioManager audioManager) {
        this.batch = batch;
        this.font = font;
        this.audioManager = audioManager;
        this.shapeRenderer = new ShapeRenderer();
        this.layout = new GlyphLayout();
    }

    /**
     * Set whether this settings UI is being displayed in-game.
     * When in-game, a quit button will be shown.
     */
    public void setInGame(boolean inGame, QuitCallback callback) {
        this.isInGame = inGame;
        this.quitCallback = callback;
        this.showingQuitConfirmation = false;
    }

    /**
     * Render the settings UI overlay.
     */
    public void render() {
        shapeRenderer.setProjectionMatrix(batch.getProjectionMatrix());

        int panelX = (int)((virtualWidth - PANEL_WIDTH) / 2);
        int panelY = (int)((virtualHeight - PANEL_HEIGHT) / 2);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(bgDark);
        shapeRenderer.rect(0, 0, virtualWidth, virtualHeight);
        shapeRenderer.end();

        if (showingQuitConfirmation) {
            renderQuitConfirmation();
        } else {
            renderMainSettings(panelX, panelY);
        }
    }

    /**
     * Render the main settings panel.
     */
    private void renderMainSettings(int panelX, int panelY) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(panelBg);
        shapeRenderer.rect(panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(accentCyan);
        shapeRenderer.rect(panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT);
        shapeRenderer.end();

        drawVolumeSlider(panelX + 50, panelY + PANEL_HEIGHT - 120, audioManager.getVolume(), sfxSliderHoverState);

        drawVolumeSlider(panelX + 50, panelY + PANEL_HEIGHT - 200, audioManager.getMusicVolume(), musicSliderHoverState);

        if (isInGame) {
            drawQuitButton(panelX, panelY);
        }

        batch.begin();

        font.setColor(accentYellow);
        font.draw(batch, "SETTINGS", panelX + 20, panelY + PANEL_HEIGHT - 20);

        font.setColor(textWhite);
        font.draw(batch, "SFX Volume", panelX + 20, panelY + PANEL_HEIGHT - 70);

        int sfxVolumePercent = Math.round(audioManager.getVolume() * 100);
        font.draw(batch, sfxVolumePercent + "%", panelX + PANEL_WIDTH - 60, panelY + PANEL_HEIGHT - 70);

        font.draw(batch, "Music Volume", panelX + 20, panelY + PANEL_HEIGHT - 150);

        int musicVolumePercent = Math.round(audioManager.getMusicVolume() * 100);
        font.draw(batch, musicVolumePercent + "%", panelX + PANEL_WIDTH - 60, panelY + PANEL_HEIGHT - 150);

        String audioStatus = audioManager.isEnabled() ? "ON" : "OFF";
        Color statusColor = audioManager.isEnabled() ? new Color(0.2f, 0.9f, 0.3f, 1f) : new Color(0.9f, 0.2f, 0.2f, 1f);
        font.setColor(statusColor);
        font.draw(batch, "SFX: " + audioStatus, panelX + 20, panelY + PANEL_HEIGHT - 240);

        String musicStatus = audioManager.isMusicEnabled() ? "ON" : "OFF";
        Color musicStatusColor = audioManager.isMusicEnabled() ? new Color(0.2f, 0.9f, 0.3f, 1f) : new Color(0.9f, 0.2f, 0.2f, 1f);
        font.setColor(musicStatusColor);
        font.draw(batch, "Music: " + musicStatus, panelX + 120, panelY + PANEL_HEIGHT - 240);

        if (isInGame) {
            int quitButtonX = panelX + (PANEL_WIDTH - BUTTON_WIDTH) / 2;
            int quitButtonY = panelY + 70;

            font.setColor(quitButtonHovered ? accentRed : textWhite);
            layout.setText(font, "QUIT TO MENU");
            font.draw(batch, "QUIT TO MENU",
                     quitButtonX + (BUTTON_WIDTH - layout.width) / 2,
                     quitButtonY + (BUTTON_HEIGHT + layout.height) / 2);
        }

        font.setColor(textWhite);
        font.getData().setScale(0.8f);
        font.draw(batch, "Click and drag sliders to adjust volume", panelX + 20, panelY + 35);
        font.draw(batch, "Press ESC to close", panelX + 20, panelY + 20);
        font.getData().setScale(1.0f);

        batch.end();
    }

    /**
     * Draw the quit button (only when in-game).
     */
    private void drawQuitButton(int panelX, int panelY) {
        int quitButtonX = panelX + (PANEL_WIDTH - BUTTON_WIDTH) / 2;
        int quitButtonY = panelY + 70;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(quitButtonHovered ? buttonHover : buttonBg);
        shapeRenderer.rect(quitButtonX, quitButtonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(quitButtonHovered ? accentRed : textGray);
        shapeRenderer.rect(quitButtonX, quitButtonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        shapeRenderer.end();
    }

    /**
     * Render the quit confirmation dialog.
     */
    private void renderQuitConfirmation() {
        int confirmWidth = 500;
        int confirmHeight = 250;
        int confirmX = (int)((virtualWidth - confirmWidth) / 2);
        int confirmY = (int)((virtualHeight - confirmHeight) / 2);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(panelBg);
        shapeRenderer.rect(confirmX, confirmY, confirmWidth, confirmHeight);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(accentRed);
        shapeRenderer.rect(confirmX, confirmY, confirmWidth, confirmHeight);
        shapeRenderer.end();

        int yesButtonX = confirmX + 80;
        int yesButtonY = confirmY + 40;
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(confirmYesHovered ? new Color(0.2f, 0.9f, 0.3f, 0.4f) : buttonBg);
        shapeRenderer.rect(yesButtonX, yesButtonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(confirmYesHovered ? new Color(0.2f, 0.9f, 0.3f, 1f) : textGray);
        shapeRenderer.rect(yesButtonX, yesButtonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        shapeRenderer.end();

        int noButtonX = confirmX + confirmWidth - 80 - BUTTON_WIDTH;
        int noButtonY = confirmY + 40;
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(confirmNoHovered ? buttonHover : buttonBg);
        shapeRenderer.rect(noButtonX, noButtonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(confirmNoHovered ? accentRed : textGray);
        shapeRenderer.rect(noButtonX, noButtonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        shapeRenderer.end();

        batch.begin();

        font.setColor(accentRed);
        font.getData().setScale(1.5f);
        layout.setText(font, "QUIT TO MAIN MENU?");
        font.draw(batch, "QUIT TO MAIN MENU?",
                 confirmX + (confirmWidth - layout.width) / 2,
                 confirmY + confirmHeight - 40);
        font.getData().setScale(1.0f);

        font.setColor(textWhite);
        font.getData().setScale(1.0f);
        layout.setText(font, "Your current progress will be lost.");
        font.draw(batch, "Your current progress will be lost.",
                 confirmX + (confirmWidth - layout.width) / 2,
                 confirmY + confirmHeight - 90);

        layout.setText(font, "Are you sure you want to quit?");
        font.draw(batch, "Are you sure you want to quit?",
                 confirmX + (confirmWidth - layout.width) / 2,
                 confirmY + confirmHeight - 120);

        font.setColor(confirmYesHovered ? new Color(0.2f, 0.9f, 0.3f, 1f) : textWhite);
        layout.setText(font, "YES");
        font.draw(batch, "YES",
                 yesButtonX + (BUTTON_WIDTH - layout.width) / 2,
                 yesButtonY + (BUTTON_HEIGHT + layout.height) / 2);

        font.setColor(confirmNoHovered ? accentRed : textWhite);
        layout.setText(font, "NO");
        font.draw(batch, "NO",
                 noButtonX + (BUTTON_WIDTH - layout.width) / 2,
                 noButtonY + (BUTTON_HEIGHT + layout.height) / 2);

        batch.end();
    }

    /**
     * Draw the volume slider.
     */
    private void drawVolumeSlider(int x, int y, float volume, int hoverState) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(sliderBg);
        shapeRenderer.rect(x, y, SLIDER_WIDTH, SLIDER_HEIGHT);
        shapeRenderer.end();

        float fillWidth = SLIDER_WIDTH * volume;
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(sliderFill);
        shapeRenderer.rect(x, y, fillWidth, SLIDER_HEIGHT);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        if (hoverState == 1) {
            shapeRenderer.setColor(accentYellow);
        } else {
            shapeRenderer.setColor(accentCyan);
        }
        shapeRenderer.rect(x, y, SLIDER_WIDTH, SLIDER_HEIGHT);
        shapeRenderer.end();

        float handleX = x + fillWidth - 5;
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(textWhite);
        shapeRenderer.rect(handleX, y - 2, 10, SLIDER_HEIGHT + 4);
        shapeRenderer.end();
    }

    /**
     * Handle mouse input for the settings UI.
     * mouseX and mouseY should be in viewport coordinates (already transformed by the screen).
     * Returns true if input was consumed by the UI.
     */
    public boolean handleInput(float mouseX, float mouseY, boolean leftButtonPressed, boolean leftButtonDown) {
        if (showingQuitConfirmation) {
            return handleQuitConfirmationInput(mouseX, mouseY, leftButtonPressed);
        } else {
            return handleMainSettingsInput(mouseX, mouseY, leftButtonPressed, leftButtonDown);
        }
    }

    /**
     * Handle input for the main settings panel.
     */
    private boolean handleMainSettingsInput(float mouseX, float mouseY, boolean leftButtonPressed, boolean leftButtonDown) {
        int panelX = (int)((virtualWidth - PANEL_WIDTH) / 2);
        int panelY = (int)((virtualHeight - PANEL_HEIGHT) / 2);

        int sfxSliderX = panelX + 50;
        int sfxSliderY = panelY + PANEL_HEIGHT - 120;

        int musicSliderX = panelX + 50;
        int musicSliderY = panelY + PANEL_HEIGHT - 200;

        boolean overSfxSlider = mouseX >= sfxSliderX && mouseX <= sfxSliderX + SLIDER_WIDTH &&
                                mouseY >= sfxSliderY && mouseY <= sfxSliderY + SLIDER_HEIGHT;

        boolean overMusicSlider = mouseX >= musicSliderX && mouseX <= musicSliderX + SLIDER_WIDTH &&
                                  mouseY >= musicSliderY && mouseY <= musicSliderY + SLIDER_HEIGHT;

        sfxSliderHoverState = overSfxSlider ? 1 : 0;
        musicSliderHoverState = overMusicSlider ? 1 : 0;

        if (leftButtonPressed && overSfxSlider) {
            isDraggingSfxSlider = true;
        }

        if (isDraggingSfxSlider && leftButtonDown) {
            float newVolume = (mouseX - sfxSliderX) / SLIDER_WIDTH;
            newVolume = Math.clamp(newVolume, 0f, 1f);
            audioManager.setVolume(newVolume);
            return true;
        }

        if (leftButtonPressed && overMusicSlider) {
            isDraggingMusicSlider = true;
        }

        if (isDraggingMusicSlider && leftButtonDown) {
            float newVolume = (mouseX - musicSliderX) / SLIDER_WIDTH;
            newVolume = Math.clamp(newVolume, 0f, 1f);
            audioManager.setMusicVolume(newVolume);
            return true;
        }

        if (!leftButtonDown) {
            isDraggingSfxSlider = false;
            isDraggingMusicSlider = false;
        }


        if (isInGame) {
            int quitButtonX = panelX + (PANEL_WIDTH - BUTTON_WIDTH) / 2;
            int quitButtonY = panelY + 70;

            quitButtonHovered = mouseX >= quitButtonX && mouseX <= quitButtonX + BUTTON_WIDTH &&
                               mouseY >= quitButtonY && mouseY <= quitButtonY + BUTTON_HEIGHT;

            if (quitButtonHovered && leftButtonPressed) {
                showingQuitConfirmation = true;
                return true;
            }
        }

        return mouseX >= panelX && mouseX <= panelX + PANEL_WIDTH && mouseY >= panelY && mouseY <= panelY + PANEL_HEIGHT;
    }

    /**
     * Handle input for the quit confirmation dialog.
     */
    private boolean handleQuitConfirmationInput(float mouseX, float mouseY, boolean leftButtonPressed) {
        int confirmWidth = 500;
        int confirmHeight = 250;
        int confirmX = (int)((virtualWidth - confirmWidth) / 2);
        int confirmY = (int)((virtualHeight - confirmHeight) / 2);

        int yesButtonX = confirmX + 80;
        int yesButtonY = confirmY + 40;
        confirmYesHovered = mouseX >= yesButtonX && mouseX <= yesButtonX + BUTTON_WIDTH &&
                           mouseY >= yesButtonY && mouseY <= yesButtonY + BUTTON_HEIGHT;

        if (confirmYesHovered && leftButtonPressed) {
            if (quitCallback != null) {
                quitCallback.onQuitToMainMenu();
            }
            showingQuitConfirmation = false;
            return true;
        }

        int noButtonX = confirmX + confirmWidth - 80 - BUTTON_WIDTH;
        int noButtonY = confirmY + 40;
        confirmNoHovered = mouseX >= noButtonX && mouseX <= noButtonX + BUTTON_WIDTH &&
                          mouseY >= noButtonY && mouseY <= noButtonY + BUTTON_HEIGHT;

        if (confirmNoHovered && leftButtonPressed) {
            showingQuitConfirmation = false;
            return true;
        }

        return mouseX >= confirmX && mouseX <= confirmX + confirmWidth &&
               mouseY >= confirmY && mouseY <= confirmY + confirmHeight;
    }

    /**
     * Dispose of resources.
     */
    public void dispose() {
        shapeRenderer.dispose();
    }
}

