package com.keystone.tactics.screens;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.utils.ImmutableArray;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.keystone.tactics.KeystoneGame;
import com.keystone.tactics.CombatDemoScreen;
import com.keystone.tactics.components.RoleComponent;
import com.keystone.tactics.audio.AudioManager;

import java.util.*;
import java.util.logging.Logger;

/**
 * Character selection screen for choosing squad composition.
 * Allows players to select 3-5 units from available roles.
 */
public class CharacterSelectScreen implements Screen {
    private static final Logger LOGGER = Logger.getLogger(CharacterSelectScreen.class.getName());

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
    private final Vector3 touchPoint;

    private final Color bgDark = new Color(0.039f, 0.039f, 0.039f, 1f);
    private final Color accentCyan = new Color(0f, 1f, 1f, 1f);
    private final Color accentYellow = new Color(1f, 0.9f, 0.2f, 1f);
    private final Color accentMagenta = new Color(1f, 0f, 1f, 1f);
    private final Color accentGreen = new Color(0.2f, 0.9f, 0.3f, 1f);
    private final Color textWhite = new Color(1f, 1f, 1f, 1f);
    private final Color textGray = new Color(0.6f, 0.6f, 0.6f, 1f);

    private final RoleComponent.Role[] availableRoles = RoleComponent.Role.values();
    private final List<RoleComponent.Role> selectedRoles = new ArrayList<>();

    private final Map<RoleComponent.Role, Texture> unitTextures = new EnumMap<>(RoleComponent.Role.class);

    private int highlightedIndex = 0;
    private static final int REQUIRED_SQUAD_SIZE = 3;

    private float fadeAlpha = 0f;
    private boolean fadingIn = true;
    private boolean fadingOut = false;
    private float pulseTimer = 0f;

    private boolean backButtonHovered = false;
    private boolean startButtonHovered = false;

    private boolean transitionToGame = false;

    public CharacterSelectScreen(KeystoneGame game) {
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

        loadUnitTextures();

        LOGGER.info("Character selection screen initialized with FitViewport (" + VIRTUAL_WIDTH + "x" + VIRTUAL_HEIGHT + ")");
    }

    /**
     * Load unit sprite textures for each role.
     */
    private void loadUnitTextures() {
        try {
            unitTextures.put(RoleComponent.Role.STRIKER, new Texture(Gdx.files.internal("units/Striker.png")));
            unitTextures.put(RoleComponent.Role.VANGUARD, new Texture(Gdx.files.internal("units/Vanguard.png")));
            unitTextures.put(RoleComponent.Role.BLASTER, new Texture(Gdx.files.internal("units/Blaster.png")));
            unitTextures.put(RoleComponent.Role.RUNNER, new Texture(Gdx.files.internal("units/Runner.png")));
            unitTextures.put(RoleComponent.Role.SUPPORT, new Texture(Gdx.files.internal("units/Support.png")));
        } catch (Exception e) {
            LOGGER.warning("Failed to load some unit textures: " + e.getMessage());
        }
    }

    @Override
    public void show() {
        fadingIn = true;
        fadeAlpha = 0f;
    }

    @Override
    public void render(float delta) {
        pulseTimer += delta;
        updateFade(delta);

        Gdx.gl.glClearColor(bgDark.r, bgDark.g, bgDark.b, bgDark.a);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        camera.update();

        batch.setProjectionMatrix(camera.combined);
        shapeRenderer.setProjectionMatrix(camera.combined);

        if (!fadingOut && fadeAlpha >= 1f) {
            handleInput();
        }

        renderBackground();

        renderRoleCardShapes();

        batch.begin();
        renderTitle();
        renderRoleCardSprites();
        renderRoleCardText();
        renderSelectedSquad();
        renderButtons();
        renderInstructions();
        batch.end();

        if (fadingIn || fadingOut) {
            renderFadeOverlay();
        }

        if (fadingOut && fadeAlpha <= 0f) {
            completeTransition();
        }
    }

    /**
     * Update fade animation.
     */
    private void updateFade(float delta) {
        if (fadingIn) {
            fadeAlpha += delta * 3f;
            if (fadeAlpha >= 1f) {
                fadeAlpha = 1f;
                fadingIn = false;
            }
        } else if (fadingOut) {
            fadeAlpha -= delta * 3f;
            if (fadeAlpha <= 0f) {
                fadeAlpha = 0f;
            }
        }
    }

    /**
     * Render fade overlay for transitions.
     */
    private void renderFadeOverlay() {
        float overlayAlpha = fadingIn ? (1f - fadeAlpha) : fadeAlpha;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(bgDark.r, bgDark.g, bgDark.b, overlayAlpha);
        shapeRenderer.rect(0, 0, VIRTUAL_WIDTH, VIRTUAL_HEIGHT);
        shapeRenderer.end();
    }

    /**
     * Complete the transition (navigate to next screen).
     */
    private void completeTransition() {
        if (transitionToGame) {
            clearEntitiesFromEngine();

            game.setScreen(new CombatDemoScreen(game, new ArrayList<>(selectedRoles)));
        } else {
            LOGGER.info("Returning to main menu");
            game.setScreen(new MainMenuScreen(game));
        }
    }

    /**
     * Clear all entities from the shared engine.
     */
    private void clearEntitiesFromEngine() {
        try {
            if (game != null && game.getEngine() != null) {
                Engine engine = game.getEngine();
                LOGGER.info("Clearing all entities from engine before starting new game...");

                ImmutableArray<Entity> entities = engine.getEntities();
                List<Entity> entitiesToRemove = new java.util.ArrayList<>();

                for (Entity entity : entities) {
                    if (entity != null) {
                        entitiesToRemove.add(entity);
                    }
                }

                for (Entity entity : entitiesToRemove) {
                    engine.removeEntity(entity);
                }
            }
        } catch (Exception e) {
            LOGGER.warning("Error clearing entities from engine: " + e.getMessage());
        }
    }

    /**
     * Render background grid pattern.
     */
    private void renderBackground() {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(accentCyan.r, accentCyan.g, accentCyan.b, 0.1f * fadeAlpha);

        for (int y = 0; y < VIRTUAL_HEIGHT; y += 50) {
            shapeRenderer.line(0, y, VIRTUAL_WIDTH, y);
        }
        for (int x = 0; x < VIRTUAL_WIDTH; x += 50) {
            shapeRenderer.line(x, 0, x, VIRTUAL_HEIGHT);
        }
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(accentCyan.r, accentCyan.g, accentCyan.b, 0.5f * fadeAlpha);
        shapeRenderer.rect(0, VIRTUAL_HEIGHT - 4, VIRTUAL_WIDTH, 4);
        shapeRenderer.setColor(accentMagenta.r, accentMagenta.g, accentMagenta.b, 0.5f * fadeAlpha);
        shapeRenderer.rect(0, 0, VIRTUAL_WIDTH, 4);
        shapeRenderer.end();
    }

    /**
     * Render screen title.
     */
    private void renderTitle() {
        titleFont.getData().setScale(2.5f);
        titleFont.setColor(accentCyan.r, accentCyan.g, accentCyan.b, fadeAlpha);

        String title = "SELECT YOUR SQUAD";
        layout.setText(titleFont, title);
        float titleX = (VIRTUAL_WIDTH - layout.width) / 2f;
        titleFont.draw(batch, title, titleX, VIRTUAL_HEIGHT - 60);

        titleFont.getData().setScale(1.0f);
        titleFont.setColor(accentYellow.r, accentYellow.g, accentYellow.b, fadeAlpha);
        String subtitle = "Choose exactly " + REQUIRED_SQUAD_SIZE + " units";
        layout.setText(titleFont, subtitle);
        float subtitleX = (VIRTUAL_WIDTH - layout.width) / 2f;
        titleFont.draw(batch, subtitle, subtitleX, VIRTUAL_HEIGHT - 100);

        titleFont.getData().setScale(1.0f);
    }

    /**
     * Render role selection card shapes (backgrounds and borders).
     */
    private void renderRoleCardShapes() {
        int padding = 20;
        int spacing = 15;
        int availableWidth = (int)VIRTUAL_WIDTH - (2 * padding);
        int cardWidth = Math.min(130, (availableWidth - (spacing * (availableRoles.length - 1))) / availableRoles.length);
        int cardHeight = 180;

        int totalWidth = (cardWidth * availableRoles.length) + (spacing * (availableRoles.length - 1));
        int startX = ((int)VIRTUAL_WIDTH - totalWidth) / 2;

        int cardY = ((int)VIRTUAL_HEIGHT - cardHeight) / 2;

        for (int i = 0; i < availableRoles.length; i++) {
            RoleComponent.Role role = availableRoles[i];
            int cardX = startX + i * (cardWidth + spacing);
            boolean isSelected = selectedRoles.contains(role);
            boolean isHighlighted = i == highlightedIndex;

            renderSingleCardShape(cardX, cardY, cardWidth, cardHeight, isSelected, isHighlighted);
        }
    }

    /**
     * Render unit sprites on role selection cards.
     * Must be called inside a SpriteBatch begin/end block.
     */
    private void renderRoleCardSprites() {
        int padding = 20;
        int spacing = 15;
        int availableWidth = (int)VIRTUAL_WIDTH - (2 * padding);
        int cardWidth = Math.min(130, (availableWidth - (spacing * (availableRoles.length - 1))) / availableRoles.length);
        int cardHeight = 180;

        int totalWidth = (cardWidth * availableRoles.length) + (spacing * (availableRoles.length - 1));
        int startX = ((int)VIRTUAL_WIDTH - totalWidth) / 2;
        int cardY = ((int)VIRTUAL_HEIGHT - cardHeight) / 2;

        for (int i = 0; i < availableRoles.length; i++) {
            RoleComponent.Role role = availableRoles[i];
            int cardX = startX + i * (cardWidth + spacing);

            Texture sprite = unitTextures.get(role);
            if (sprite != null) {
                float spriteSize = 48f;
                float spriteX = cardX + (cardWidth - spriteSize) / 2f;
                float spriteY = cardY + cardHeight - spriteSize - 30;

                Color batchColor = batch.getColor();
                batch.setColor(batchColor.r, batchColor.g, batchColor.b, fadeAlpha);

                batch.draw(sprite, spriteX, spriteY, spriteSize, spriteSize);

                batch.setColor(batchColor.r, batchColor.g, batchColor.b, 1f);
            }
        }
    }

    /**
     * Render role selection card text.
     */
    private void renderRoleCardText() {
        int padding = 20;
        int spacing = 15;
        int availableWidth = (int)VIRTUAL_WIDTH - (2 * padding);
        int cardWidth = Math.min(130, (availableWidth - (spacing * (availableRoles.length - 1))) / availableRoles.length);
        int cardHeight = 180;

        int totalWidth = (cardWidth * availableRoles.length) + (spacing * (availableRoles.length - 1));
        int startX = ((int)VIRTUAL_WIDTH - totalWidth) / 2;

        int cardY = ((int)VIRTUAL_HEIGHT - cardHeight) / 2;

        menuFont.getData().setScale(1.2f);

        for (int i = 0; i < availableRoles.length; i++) {
            RoleComponent.Role role = availableRoles[i];
            int cardX = startX + i * (cardWidth + spacing);
            boolean isSelected = selectedRoles.contains(role);

            renderSingleCardText(cardX, cardY, cardWidth, cardHeight, role, isSelected);
        }

        menuFont.getData().setScale(1.0f);
    }

    /**
     * Render a single role card shape (background and border).
     */
    private void renderSingleCardShape(int x, int y, int width, int height, boolean selected, boolean highlighted) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        if (selected) {
            shapeRenderer.setColor(accentGreen.r, accentGreen.g, accentGreen.b, 0.4f * fadeAlpha);
        } else if (highlighted) {
            float pulse = (float) Math.sin(pulseTimer * 3.0) * 0.2f + 0.3f;
            shapeRenderer.setColor(accentCyan.r, accentCyan.g, accentCyan.b, pulse * fadeAlpha);
        } else {
            shapeRenderer.setColor(0.15f, 0.15f, 0.15f, 0.8f * fadeAlpha);
        }
        shapeRenderer.rect(x, y, width, height);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        if (selected) {
            Gdx.gl.glLineWidth(3f);
            shapeRenderer.setColor(accentGreen.r, accentGreen.g, accentGreen.b, fadeAlpha);
            shapeRenderer.rect(x, y, width, height);
            shapeRenderer.setColor(accentGreen.r, accentGreen.g, accentGreen.b, 0.5f * fadeAlpha);
            shapeRenderer.rect(x + 2, y + 2, width - 4, height - 4);
            Gdx.gl.glLineWidth(1f);
        } else if (highlighted) {
            Gdx.gl.glLineWidth(2f);
            shapeRenderer.setColor(accentCyan.r, accentCyan.g, accentCyan.b, fadeAlpha);
            shapeRenderer.rect(x, y, width, height);
            Gdx.gl.glLineWidth(1f);
        } else {
            shapeRenderer.setColor(textGray.r, textGray.g, textGray.b, 0.5f * fadeAlpha);
            shapeRenderer.rect(x, y, width, height);
        }
        shapeRenderer.end();
    }

    /**
     * Render a single role card text (name, description, selected indicator).
     */
    private void renderSingleCardText(int x, int y, int width, int height, RoleComponent.Role role, boolean selected) {
        menuFont.getData().setScale(1.0f);
        menuFont.setColor(textWhite.r, textWhite.g, textWhite.b, fadeAlpha);
        String roleName = role.name();
        layout.setText(menuFont, roleName);
        menuFont.draw(batch, roleName, x + (width - layout.width) / 2f, y + height - 20);

        menuFont.getData().setScale(0.65f);
        menuFont.setColor(textGray.r, textGray.g, textGray.b, fadeAlpha);
        String description = getRoleDescription(role);
        String[] lines = description.split("\n");
        float lineY = y + 75;
        for (String line : lines) {
            layout.setText(menuFont, line);
            menuFont.draw(batch, line, x + (width - layout.width) / 2f, lineY);
            lineY -= 16;
        }

        if (selected) {
            menuFont.getData().setScale(1.5f);
            menuFont.setColor(accentGreen.r, accentGreen.g, accentGreen.b, fadeAlpha);
            layout.setText(menuFont, "✓");
            menuFont.draw(batch, "✓", x + (width - layout.width) / 2f, y + 20);

            menuFont.getData().setScale(0.7f);
            menuFont.setColor(accentGreen.r, accentGreen.g, accentGreen.b, fadeAlpha);
            layout.setText(menuFont, "SELECTED");
            menuFont.draw(batch, "SELECTED", x + (width - layout.width) / 2f, y + 8);
        }

        menuFont.getData().setScale(1.2f);
    }

    /**
     * Get role description for display with archetype keywords.
     */
    private String getRoleDescription(RoleComponent.Role role) {
        return switch (role) {
            case STRIKER -> "Melee DPS\nBleeds";
            case VANGUARD -> "Tank\nControl";
            case BLASTER -> "AOE Damage\nRanged";
            case RUNNER -> "High Mobility\nUtility";
            case SUPPORT -> "Buffs\nAP Battery";
        };
    }

    /**
     * Render selected squad summary.
     */
    private void renderSelectedSquad() {
        menuFont.getData().setScale(1.0f);

        if (selectedRoles.size() == REQUIRED_SQUAD_SIZE) {
            menuFont.setColor(accentGreen.r, accentGreen.g, accentGreen.b, fadeAlpha);
        } else {
            menuFont.setColor(accentYellow.r, accentYellow.g, accentYellow.b, fadeAlpha);
        }

        String squadText = "Squad: " + selectedRoles.size() + "/" + REQUIRED_SQUAD_SIZE;
        layout.setText(menuFont, squadText);
        menuFont.draw(batch, squadText, (VIRTUAL_WIDTH - layout.width) / 2f, 200);

        if (!selectedRoles.isEmpty()) {
            menuFont.setColor(textWhite.r, textWhite.g, textWhite.b, fadeAlpha);
            StringBuilder roles = new StringBuilder();
            for (RoleComponent.Role role : selectedRoles) {
                if (!roles.isEmpty()) roles.append(", ");
                roles.append(role.name());
            }
            layout.setText(menuFont, roles.toString());
            menuFont.draw(batch, roles.toString(), (VIRTUAL_WIDTH - layout.width) / 2f, 170);
        }
    }

    /**
     * Render Back and Start buttons.
     */
    private void renderButtons() {
        menuFont.getData().setScale(1.3f);

        if (backButtonHovered) {
            menuFont.setColor(accentCyan.r, accentCyan.g, accentCyan.b, fadeAlpha);
        } else {
            menuFont.setColor(textGray.r, textGray.g, textGray.b, fadeAlpha);
        }
        menuFont.draw(batch, "< BACK", 50, 100);

        if (selectedRoles.size() == REQUIRED_SQUAD_SIZE) {
            if (startButtonHovered) {
                menuFont.setColor(accentGreen.r, accentGreen.g, accentGreen.b, fadeAlpha);
            } else {
                menuFont.setColor(textWhite.r, textWhite.g, textWhite.b, fadeAlpha);
            }
            menuFont.draw(batch, "START >", VIRTUAL_WIDTH - 150, 100);
        } else {
            menuFont.setColor(textGray.r, textGray.g, textGray.b, 0.3f * fadeAlpha);
            menuFont.draw(batch, "START >", VIRTUAL_WIDTH - 150, 100);
        }

        menuFont.getData().setScale(1.0f);
    }

    /**
     * Render control instructions.
     */
    private void renderInstructions() {
        menuFont.setColor(textWhite.r, textWhite.g, textWhite.b, 0.7f * fadeAlpha);
        String instructions = "Arrow Keys / Click to Select | Enter/Space to Toggle | ESC to Go Back";
        layout.setText(menuFont, instructions);
        menuFont.draw(batch, instructions, (VIRTUAL_WIDTH - layout.width) / 2f, 50);
    }

    /**
     * Handle user input.
     */
    private void handleInput() {
        handleKeyboardNavigation();

        handleMouseInput();

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            goBack();
        }
    }

    /**
     * Handle keyboard navigation.
     */
    private void handleKeyboardNavigation() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)) {
            highlightedIndex--;
            if (highlightedIndex < 0) highlightedIndex = availableRoles.length - 1;
            playClickSound();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) {
            highlightedIndex++;
            if (highlightedIndex >= availableRoles.length) highlightedIndex = 0;
            playClickSound();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            toggleRoleSelection(availableRoles[highlightedIndex]);
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.S) && selectedRoles.size() == REQUIRED_SQUAD_SIZE) {
            startGame();
        }
    }

    /**
     * Handle mouse input.
     */
    private void handleMouseInput() {
        touchPoint.set(Gdx.input.getX(), Gdx.input.getY(), 0);
        viewport.unproject(touchPoint);
        float mouseX = touchPoint.x;
        float mouseY = touchPoint.y;

        int padding = 20;
        int spacing = 15;
        int availableWidth = (int)VIRTUAL_WIDTH - (2 * padding);
        int cardWidth = Math.min(130, (availableWidth - (spacing * (availableRoles.length - 1))) / availableRoles.length);
        int cardHeight = 180;

        int totalWidth = (cardWidth * availableRoles.length) + (spacing * (availableRoles.length - 1));
        int startX = ((int)VIRTUAL_WIDTH - totalWidth) / 2;

        int cardY = ((int)VIRTUAL_HEIGHT - cardHeight) / 2;

        for (int i = 0; i < availableRoles.length; i++) {
            int cardX = startX + i * (cardWidth + spacing);
            if (mouseX >= cardX && mouseX <= cardX + cardWidth &&
                mouseY >= cardY && mouseY <= cardY + cardHeight) {
                highlightedIndex = i;

                if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                    toggleRoleSelection(availableRoles[i]);
                }
                break;
            }
        }

        backButtonHovered = mouseX >= 50 && mouseX <= 150 && mouseY >= 80 && mouseY <= 120;
        if (backButtonHovered && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            goBack();
        }

        if (selectedRoles.size() == REQUIRED_SQUAD_SIZE) {
            startButtonHovered = mouseX >= VIRTUAL_WIDTH - 150 && mouseX <= VIRTUAL_WIDTH - 50 &&
                                mouseY >= 80 && mouseY <= 120;
            if (startButtonHovered && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                startGame();
            }
        } else {
            startButtonHovered = false;
        }
    }

    /**
     * Toggle role selection.
     */
    private void toggleRoleSelection(RoleComponent.Role role) {
        if (selectedRoles.contains(role)) {
            selectedRoles.remove(role);
            playClickSound();
        } else if (selectedRoles.size() < REQUIRED_SQUAD_SIZE) {
            selectedRoles.add(role);
            playClickSound();
        }
    }

    /**
     * Go back to main menu.
     */
    private void goBack() {
        playClickSound();
        transitionToGame = false;
        fadingOut = true;
        fadingIn = false;
        LOGGER.info("Returning to main menu");
    }

    /**
     * Start game with selected squad.
     */
    private void startGame() {
        if (selectedRoles.size() == REQUIRED_SQUAD_SIZE) {
            playClickSound();
            transitionToGame = true;
            fadingOut = true;
            fadingIn = false;
            LOGGER.info("Starting game with selected squad");
        }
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

        for (Texture texture : unitTextures.values()) {
            if (texture != null) {
                texture.dispose();
            }
        }
        unitTextures.clear();

        LOGGER.info("Character selection screen disposed");
    }
}

