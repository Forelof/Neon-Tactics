package com.keystone.tactics.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.keystone.tactics.KeystoneGame;
import com.keystone.tactics.ui.SettingsUI;
import com.keystone.tactics.audio.AudioManager;

import java.util.logging.Logger;

/**
 * Settings screen for audio volume control and game settings.
 * Displays volume slider and allows adjustment of game settings.
 */
public class SettingsScreen implements Screen {
    private static final Logger LOGGER = Logger.getLogger(SettingsScreen.class.getName());

    private static final float VIRTUAL_WIDTH = 1280f;
    private static final float VIRTUAL_HEIGHT = 720f;

    private final KeystoneGame game;
    private final SpriteBatch batch;
    private final BitmapFont titleFont;
    private final BitmapFont menuFont;
    private final ShapeRenderer shapeRenderer;
    private final GlyphLayout layout;
    private final SettingsUI settingsUI;

    private final Viewport viewport;
    private final OrthographicCamera camera;
    private final Vector3 touchPoint;

    private final Color bgDark = new Color(0.039f, 0.039f, 0.039f, 1f);
    private final Color accentCyan = new Color(0f, 1f, 1f, 1f);
    private final Color accentYellow = new Color(1f, 0.9f, 0.2f, 1f);
    private final Color textWhite = new Color(1f, 1f, 1f, 1f);
    private final Color textGray = new Color(0.6f, 0.6f, 0.6f, 1f);

    private float pulseTimer = 0f;
    private float glowIntensity = 0f;

    private boolean backButtonHovered = false;

    public SettingsScreen(KeystoneGame game) {
        this.game = game;

        this.camera = new OrthographicCamera();
        this.viewport = new FitViewport(VIRTUAL_WIDTH, VIRTUAL_HEIGHT, camera);
        this.viewport.apply();
        this.camera.position.set(VIRTUAL_WIDTH / 2f, VIRTUAL_HEIGHT / 2f, 0);
        this.camera.update();

        this.batch = new SpriteBatch();
        this.titleFont = new BitmapFont();
        this.menuFont = new BitmapFont();
        this.shapeRenderer = new ShapeRenderer();
        this.layout = new GlyphLayout();
        this.touchPoint = new Vector3();

        this.settingsUI = new SettingsUI(batch, menuFont, game.getAudioManager());

        LOGGER.info("Settings screen initialized with FitViewport (" + VIRTUAL_WIDTH + "x" + VIRTUAL_HEIGHT + ")");
    }

    @Override
    public void show() {
    }

    @Override
    public void render(float delta) {
        pulseTimer += delta;
        glowIntensity = (float) Math.sin(pulseTimer * 2.0) * 0.5f + 0.5f;

        Gdx.gl.glClearColor(bgDark.r, bgDark.g, bgDark.b, bgDark.a);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        camera.update();

        batch.setProjectionMatrix(camera.combined);
        shapeRenderer.setProjectionMatrix(camera.combined);

        handleInput();

        renderBackground();

        batch.begin();
        renderTitle();
        renderInstructions();
        batch.end();

        settingsUI.render();

        batch.begin();
        renderBackButton();
        batch.end();
    }

    /**
     * Render background grid pattern.
     */
    private void renderBackground() {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(accentCyan.r, accentCyan.g, accentCyan.b, 0.15f);

        int gridSize = 50;
        for (int x = 0; x < VIRTUAL_WIDTH; x += gridSize) {
            shapeRenderer.line(x, 0, x, VIRTUAL_HEIGHT);
        }
        for (int y = 0; y < VIRTUAL_HEIGHT; y += gridSize) {
            shapeRenderer.line(0, y, VIRTUAL_WIDTH, y);
        }

        shapeRenderer.end();
    }

    /**
     * Render settings title.
     */
    private void renderTitle() {
        titleFont.getData().setScale(3.0f);
        titleFont.setColor(accentCyan);

        String title = "SETTINGS";
        layout.setText(titleFont, title);
        float titleX = (VIRTUAL_WIDTH - layout.width) / 2f;
        float titleY = VIRTUAL_HEIGHT - 80;

        titleFont.draw(batch, title, titleX, titleY);
        titleFont.getData().setScale(1.0f);

        menuFont.getData().setScale(1.2f);
        menuFont.setColor(accentYellow);

        String subtitle = "Audio & Controls";
        layout.setText(menuFont, subtitle);
        float subtitleX = (VIRTUAL_WIDTH - layout.width) / 2f;
        float subtitleY = titleY - 50;

        menuFont.draw(batch, subtitle, subtitleX, subtitleY);
        menuFont.getData().setScale(1.0f);
    }

    /**
     * Render control instructions.
     */
    private void renderInstructions() {
        menuFont.setColor(textWhite);
        String instructions = "Use slider to adjust volume | ESC or Back to return";
        layout.setText(menuFont, instructions);
        float instructionsX = (VIRTUAL_WIDTH - layout.width) / 2f;

        menuFont.draw(batch, instructions, instructionsX, 100);
    }

    /**
     * Render back button.
     */
    private void renderBackButton() {

        menuFont.getData().setScale(1.5f);

        String backText = "< Back to Menu";
        layout.setText(menuFont, backText);
        float backX = 50;
        float backY = 50;

        if (backButtonHovered) {
            menuFont.setColor(accentCyan.r, accentCyan.g, accentCyan.b, 0.8f + glowIntensity * 0.2f);
        } else {
            menuFont.setColor(textGray);
        }

        menuFont.draw(batch, backText, backX, backY);
        menuFont.getData().setScale(1.0f);
    }

    /**
     * Handle keyboard and mouse input.
     */
    private void handleInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            goBackToMenu();
            return;
        }

        touchPoint.set(Gdx.input.getX(), Gdx.input.getY(), 0);
        viewport.unproject(touchPoint);
        float mouseX = touchPoint.x;
        float mouseY = touchPoint.y;

        boolean leftButtonPressed = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean leftButtonDown = Gdx.input.isButtonPressed(Input.Buttons.LEFT);

        if (settingsUI.handleInput(mouseX, mouseY, leftButtonPressed, leftButtonDown)) {
            return;
        }

        handleBackButtonHover(mouseX, mouseY);

        if (leftButtonPressed && backButtonHovered) {
            goBackToMenu();
        }
    }

    /**
     * Handle mouse hover for back button.
     */
    private void handleBackButtonHover(float mouseX, float mouseY) {
        float backX = 50;
        float backY = 50;
        float backWidth = 200;
        float backHeight = 40;

        backButtonHovered = mouseX >= backX && mouseX <= backX + backWidth &&
                           mouseY >= backY - backHeight && mouseY <= backY + 10;
    }

    /**
     * Go back to main menu.
     */
    private void goBackToMenu() {
        playClickSound();
        LOGGER.info("Returning to main menu from settings");
        game.setScreen(new MainMenuScreen(game));
    }

    /**
     * Play UI click sound.
     */
    private void playClickSound() {
        try {
            AudioManager audioManager = game.getAudioManager();
            if (audioManager != null) {
                audioManager.play(AudioManager.SoundEffect.CLICK);
            }
        } catch (Exception e) {
            LOGGER.warning("Failed to play click sound: " + e.getMessage());
        }
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        camera.position.set(VIRTUAL_WIDTH / 2f, VIRTUAL_HEIGHT / 2f, 0);
        camera.update();
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {
    }

    @Override
    public void dispose() {
        if (batch != null) batch.dispose();
        if (titleFont != null) titleFont.dispose();
        if (menuFont != null) menuFont.dispose();
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (settingsUI != null) settingsUI.dispose();
    }
}

