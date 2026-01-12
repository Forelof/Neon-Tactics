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
import com.keystone.tactics.audio.AudioManager;

import java.util.logging.Logger;

/**
 * Main menu screen with neon aesthetic.
 * Provides navigation to game modes, settings, and quit.
 */
public class MainMenuScreen implements Screen {
    private static final Logger LOGGER = Logger.getLogger(MainMenuScreen.class.getName());

    private static final float VIRTUAL_WIDTH = 1280f;
    private static final float VIRTUAL_HEIGHT = 720f;

    private final KeystoneGame game;
    private final SpriteBatch batch;
    private final BitmapFont titleFont;
    private final BitmapFont menuFont;
    private final ShapeRenderer shapeRenderer;
    private final GlyphLayout layout;

    private final Viewport viewport;
    private final OrthographicCamera camera;
    private final Vector3 touchPoint; // For input coordinate transformation

    private enum MenuOption {
        START_GAME("Start Game"),
        SETTINGS("Settings"),
        QUIT("Quit");

        private final String displayText;

        MenuOption(String displayText) {
            this.displayText = displayText;
        }

        public String getDisplayText() {
            return displayText;
        }
    }

    private int selectedIndex = 0;
    private final MenuOption[] menuOptions = MenuOption.values();

    private final Color bgDark = new Color(0.039f, 0.039f, 0.039f, 1f); // #0A0A0A (deep space black)
    private final Color accentCyan = new Color(0f, 1f, 1f, 1f); // #00FFFF
    private final Color accentYellow = new Color(1f, 0.9f, 0.2f, 1f); // #FFE633
    private final Color accentMagenta = new Color(1f, 0f, 1f, 1f); // #FF00FF
    private final Color textWhite = new Color(1f, 1f, 1f, 1f);
    private final Color textGray = new Color(0.6f, 0.6f, 0.6f, 1f);

    private float pulseTimer = 0f;
    private float glowIntensity = 0f;

    public MainMenuScreen(KeystoneGame game) {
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

        LOGGER.info("Main menu screen initialized with FitViewport (" + VIRTUAL_WIDTH + "x" + VIRTUAL_HEIGHT + ")");
    }

    @Override
    public void show() {
    }

    @Override
    public void render(float delta) {
        pulseTimer += delta;
        glowIntensity = (float) Math.sin(pulseTimer * 2.0) * 0.5f + 0.5f;

        handleInput();

        Gdx.gl.glClearColor(bgDark.r, bgDark.g, bgDark.b, bgDark.a);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        camera.update();

        batch.setProjectionMatrix(camera.combined);
        shapeRenderer.setProjectionMatrix(camera.combined);

        renderBackground();

        batch.begin();
        renderTitle();
        renderMenuOptions();
        renderInstructions();
        batch.end();
    }

    /**
     * Render animated background with neon grid pattern.
     */
    private void renderBackground() {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(accentCyan.r, accentCyan.g, accentCyan.b, 0.1f);

        for (int y = 0; y < VIRTUAL_HEIGHT; y += 50) {
            shapeRenderer.line(0, y, VIRTUAL_WIDTH, y);
        }

        for (int x = 0; x < VIRTUAL_WIDTH; x += 50) {
            shapeRenderer.line(x, 0, x, VIRTUAL_HEIGHT);
        }

        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(accentCyan.r, accentCyan.g, accentCyan.b, 0.5f);
        shapeRenderer.rect(0, VIRTUAL_HEIGHT - 4, VIRTUAL_WIDTH, 4);

        shapeRenderer.setColor(accentMagenta.r, accentMagenta.g, accentMagenta.b, 0.5f);
        shapeRenderer.rect(0, 0, VIRTUAL_WIDTH, 4);

        shapeRenderer.end();
    }

    /**
     * Render game title.
     */
    private void renderTitle() {
        titleFont.getData().setScale(3.0f);
        titleFont.setColor(accentCyan);

        String title = "NEON TACTICS";
        layout.setText(titleFont, title);
        float titleX = (VIRTUAL_WIDTH - layout.width) / 2f;
        float titleY = VIRTUAL_HEIGHT - 100;

        titleFont.draw(batch, title, titleX, titleY);

        titleFont.getData().setScale(1.0f);
        titleFont.setColor(accentYellow);
        String subtitle = "Wave-Based Tactical Roguelike";
        layout.setText(titleFont, subtitle);
        float subtitleX = (VIRTUAL_WIDTH - layout.width) / 2f;
        titleFont.draw(batch, subtitle, subtitleX, titleY - 40);

        titleFont.getData().setScale(1.0f);
    }

    /**
     * Render menu options with selection highlight.
     */
    private void renderMenuOptions() {
        int startY = (int)(VIRTUAL_HEIGHT / 2 + 50);
        int spacing = 60;

        menuFont.getData().setScale(1.5f);

        for (int i = 0; i < menuOptions.length; i++) {
            MenuOption option = menuOptions[i];
            float y = startY - (i * spacing);

            String text = option.getDisplayText();
            layout.setText(menuFont, text);
            float textWidth = layout.width;
            float x = (VIRTUAL_WIDTH - textWidth) / 2f;

            if (i == selectedIndex) {
                menuFont.setColor(accentCyan.r, accentCyan.g, accentCyan.b, 0.8f + glowIntensity * 0.2f);

                menuFont.draw(batch, "> ", x - 40, y);
                menuFont.draw(batch, " <", x + textWidth + 10, y);
            } else {
                menuFont.setColor(textGray);
            }

            menuFont.draw(batch, text, x, y);
        }

        menuFont.getData().setScale(1.0f);
    }

    /**
     * Render control instructions at bottom of screen.
     */
    private void renderInstructions() {
        menuFont.setColor(textWhite);
        String instructions = "Arrow Keys / WASD / Mouse | Enter / Click to Select";
        layout.setText(menuFont, instructions);
        float instructionsX = (VIRTUAL_WIDTH - layout.width) / 2f;

        menuFont.draw(batch, instructions, instructionsX, 50);
    }

    /**
     * Handle keyboard and mouse input.
     */
    private void handleInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            selectedIndex--;
            if (selectedIndex < 0) {
                selectedIndex = menuOptions.length - 1;
            }
            playClickSound();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            selectedIndex++;
            if (selectedIndex >= menuOptions.length) {
                selectedIndex = 0;
            }
            playClickSound();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            selectCurrentOption();
        }

        handleMouseHover();

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT) && handleMouseClick()) {
                selectCurrentOption();
            }

    }

    /**
     * Handle mouse hover to update selection.
     */
    private void handleMouseHover() {
        touchPoint.set(Gdx.input.getX(), Gdx.input.getY(), 0);
        viewport.unproject(touchPoint);
        float mouseX = touchPoint.x;
        float mouseY = touchPoint.y;

        int startY = (int)(VIRTUAL_HEIGHT / 2 + 50);
        int spacing = 60;

        menuFont.getData().setScale(1.5f);

        for (int i = 0; i < menuOptions.length; i++) {
            MenuOption option = menuOptions[i];
            float y = startY - (i * spacing);

            String text = option.getDisplayText();
            layout.setText(menuFont, text);
            float textWidth = layout.width;
            float x = (VIRTUAL_WIDTH - textWidth) / 2f;

            float leftBound = x - 50;
            float rightBound = x + textWidth + 50;
            float topBound = y + 10;
            float bottomBound = y - 40;

            if (mouseX >= leftBound && mouseX <= rightBound &&
                mouseY >= bottomBound && mouseY <= topBound && selectedIndex != i) {
                    selectedIndex = i;
                }

        }

        menuFont.getData().setScale(1.0f);
    }

    /**
     * Handle mouse click detection.
     * Returns true if click was on a menu option.
     */
    private boolean handleMouseClick() {
        touchPoint.set(Gdx.input.getX(), Gdx.input.getY(), 0);
        viewport.unproject(touchPoint);
        float mouseX = touchPoint.x;
        float mouseY = touchPoint.y;

        int startY = (int)(VIRTUAL_HEIGHT / 2 + 50);
        int spacing = 60;

        menuFont.getData().setScale(1.5f);

        for (int i = 0; i < menuOptions.length; i++) {
            MenuOption option = menuOptions[i];
            float y = startY - (i * spacing);

            String text = option.getDisplayText();
            layout.setText(menuFont, text);
            float textWidth = layout.width;
            float x = (VIRTUAL_WIDTH - textWidth) / 2f;

            float leftBound = x - 50;
            float rightBound = x + textWidth + 50;
            float topBound = y + 10;
            float bottomBound = y - 40;

            if (mouseX >= leftBound && mouseX <= rightBound &&
                mouseY >= bottomBound && mouseY <= topBound) {
                selectedIndex = i;
                menuFont.getData().setScale(1.0f);
                return true;
            }
        }

        menuFont.getData().setScale(1.0f);
        return false;
    }

    /**
     * Execute the selected menu option.
     */
    private void selectCurrentOption() {
        playClickSound();
        MenuOption selected = menuOptions[selectedIndex];

        LOGGER.info("Selected menu option: " + selected.name());

        switch (selected) {
            case START_GAME:
                showCharacterSelect();
                break;
            case SETTINGS:
                showSettings();
                break;
            case QUIT:
                quitGame();
                break;
        }
    }

    /**
     * Show character select screen (goes to squad selection before starting game).
     */
    private void showCharacterSelect() {
        LOGGER.info("Opening character select screen");
        game.setScreen(new CharacterSelectScreen(game));
    }

    /**
     * Show settings screen.
     */
    private void showSettings() {
        LOGGER.info("Opening settings screen");
        game.setScreen(new SettingsScreen(game));
    }

    /**
     * Quit the game.
     */
    private void quitGame() {
        LOGGER.info("Quitting game...");
        Gdx.app.exit();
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
        batch.dispose();
        titleFont.dispose();
        menuFont.dispose();
        shapeRenderer.dispose();
        LOGGER.info("Main menu screen disposed");
    }
}

