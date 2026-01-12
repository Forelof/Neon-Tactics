package com.keystone.tactics;

import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.grids.SimpleGrid;
import com.keystone.tactics.grids.Tile;
import com.keystone.tactics.rendering.GridRenderer;
import com.keystone.tactics.rendering.UnitRenderer;
import com.keystone.tactics.rendering.EffectRenderer;
import com.keystone.tactics.rendering.StatusEffectRenderer;
import com.keystone.tactics.systems.GridSystem;
import com.keystone.tactics.systems.WaveSpawner;
import com.keystone.tactics.systems.HighScoreManager;
import com.keystone.tactics.systems.MovementSystem;
import com.keystone.tactics.systems.AbilitySystem;
import com.keystone.tactics.systems.EnemyAISystem;
import com.keystone.tactics.systems.HazardSystem;
import com.keystone.tactics.systems.ScoringSystem;
import com.keystone.tactics.systems.StatusEffectSystem;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.systems.*;
import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.components.StatsComponent;
import com.keystone.tactics.components.RoleComponent;
import com.keystone.tactics.components.SpriteComponent;
import com.keystone.tactics.components.ScoreComponent;
import com.keystone.tactics.components.AbilityComponent;
import com.keystone.tactics.components.EnemyTypeComponent;
import com.keystone.tactics.components.AbilityIntentComponent;
import com.keystone.tactics.components.OccupancyComponent;
import com.keystone.tactics.components.TileComponent;
import com.keystone.tactics.factories.SquadFactory;
import com.keystone.tactics.enemies.EnemyType;
import com.keystone.tactics.interfaces.Ability;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.targets.TileTarget;
import com.keystone.tactics.targets.UnitTarget;
import com.keystone.tactics.ui.GameUI;
import com.keystone.tactics.ui.UpgradeSelectionUI;
import com.keystone.tactics.ui.GameOverUI;
import com.keystone.tactics.ui.SettingsUI;
import com.keystone.tactics.audio.AudioManager;
import com.badlogic.ashley.core.Entity;
import java.util.ArrayList;
import java.util.Optional;
import java.util.Queue;
import java.util.LinkedList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Combat demo screen rewritten to be ECS-first. No domain Unit usage.
 */
public class CombatDemoScreen implements Screen {
    private SpriteBatch batch;
    private BitmapFont font;
    private static final Logger LOGGER = Logger.getLogger(CombatDemoScreen.class.getName());

    private static final float UI_VIRTUAL_WIDTH = 1280f;
    private static final float UI_VIRTUAL_HEIGHT = 720f;
    private Viewport uiViewport;
    private OrthographicCamera uiCamera;
    private Vector3 uiTouchPoint;

    private SimpleGrid grid;
    private GameState state;

    private GridRenderer gridRenderer;
    private UnitRenderer unitRenderer;
    private EffectRenderer effectRenderer;
    private StatusEffectRenderer statusEffectRenderer;
    private WaveSpawner waveSpawner;
    private GameUI gameUI;
    private UpgradeSelectionUI upgradeUI;
    private GameOverUI gameOverUI;
    private SettingsUI settingsUI;
    private HighScoreManager highScoreManager;

    private boolean gameOver = false;
    private boolean settingsOpen = false;
    private boolean disposed = false;
    private final KeystoneGame game;

    private Map<RoleComponent.Role, Texture> unitTextures;

    private Map<EnemyType, Texture> enemyTextures;

    private Entity selectedEntity = null;

    private boolean pendingMove = false;
    private int pendingTargetX = -1;
    private int pendingTargetY = -1;

    private Ability pendingAbility = null;
    private boolean abilityTargetingMode = false;

    private int lastComputedX = Integer.MIN_VALUE;
    private int lastComputedY = Integer.MIN_VALUE;
    private int lastComputedAP = Integer.MIN_VALUE;

    private int lastObservedTurnNumber = -1;
    private boolean lastObservedPlayerTurn = false;

    private final List<RoleComponent.Role> selectedSquadRoles;

    /**
     * Constructor with custom squad selection from character selection screen.
     * @param game The main game instance
     * @param selectedRoles List of exactly 3 selected roles
     */
    public CombatDemoScreen(KeystoneGame game, List<RoleComponent.Role> selectedRoles) {
        this.game = game;
        this.selectedSquadRoles = new ArrayList<>();
        if (selectedRoles != null && !selectedRoles.isEmpty()) {
            this.selectedSquadRoles.addAll(selectedRoles);
        }
        initialize();
    }

    public CombatDemoScreen(KeystoneGame game) {
        this.game = game;
        this.selectedSquadRoles = new ArrayList<>();
        initialize();
    }

    /**
     * Initialize the combat screen (shared between constructors).
     */
    private void initialize() {
        this.batch = new SpriteBatch();
        this.font = new BitmapFont();

        this.uiCamera = new OrthographicCamera();
        this.uiViewport = new FitViewport(UI_VIRTUAL_WIDTH, UI_VIRTUAL_HEIGHT, uiCamera);
        this.uiViewport.apply();
        this.uiCamera.position.set(UI_VIRTUAL_WIDTH / 2f, UI_VIRTUAL_HEIGHT / 2f, 0);
        this.uiCamera.update();
        this.uiTouchPoint = new Vector3();
        LOGGER.info("Initialized UI viewport for overlays (" + UI_VIRTUAL_WIDTH + "x" + UI_VIRTUAL_HEIGHT + ")");

        this.highScoreManager = new HighScoreManager();

        this.unitTextures = new HashMap<>();
        try {
            unitTextures.put(RoleComponent.Role.STRIKER, new Texture(Gdx.files.internal("units/Striker.png")));
            unitTextures.put(RoleComponent.Role.VANGUARD, new Texture(Gdx.files.internal("units/Vanguard.png")));
            unitTextures.put(RoleComponent.Role.BLASTER, new Texture(Gdx.files.internal("units/Blaster.png")));
            unitTextures.put(RoleComponent.Role.RUNNER, new Texture(Gdx.files.internal("units/Runner.png")));
            unitTextures.put(RoleComponent.Role.SUPPORT, new Texture(Gdx.files.internal("units/Support.png")));
            LOGGER.info("Loaded unit sprite textures for all 5 roles");
        } catch (Exception e) {
            LOGGER.warning("Failed to load unit textures: " + e.getMessage());
        }

        this.enemyTextures = new HashMap<>();
        try {
            enemyTextures.put(EnemyType.GRUNT, new Texture(Gdx.files.internal("units/Grunt.png")));
            enemyTextures.put(EnemyType.CHARGER, new Texture(Gdx.files.internal("units/Charger.png")));
            enemyTextures.put(EnemyType.BOMBER, new Texture(Gdx.files.internal("units/Bomber.png")));
            enemyTextures.put(EnemyType.BRUISER, new Texture(Gdx.files.internal("units/Bruiser.png")));
            LOGGER.info("Loaded enemy sprite textures for 4 enemy types");
        } catch (Exception e) {
            LOGGER.warning("Failed to load enemy textures: " + e.getMessage());
        }

        this.grid = new SimpleGrid(8, 8, new Tile(true));
        this.state = new GameState(grid);

        if (game.getAudioManager() != null) {
            state.setAudioManager(game.getAudioManager());
        }

        if (game.getEngine() != null) {
            try { state.attachEngine(game.getEngine()); } catch (Exception ignored) { }

            GridSystem gridSystem = new GridSystem(grid);
            game.getEngine().addSystem(gridSystem);
            game.getEngine().addSystem(new MovementSystem(state));
            game.getEngine().addSystem(new AbilitySystem(state));
            game.getEngine().addSystem(new EnemyAISystem(state));
            game.getEngine().addSystem(new HazardSystem(state));
            game.getEngine().addSystem(new HealthKitSystem(state));
            game.getEngine().addSystem(new ScoringSystem());
            game.getEngine().addSystem(new StatusEffectSystem(state));
            LOGGER.info("Added GridSystem, MovementSystem, AbilitySystem, EnemyAISystem, HazardSystem, HealthKitSystem, ScoringSystem, and StatusEffectSystem to engine");
        }

        if (state.getEngine() != null) {
            List<Entity> playerSquad;

            if (!selectedSquadRoles.isEmpty()) {
                playerSquad = SquadFactory.spawnCustomPlayerSquad(state.getEngine(), selectedSquadRoles);
            } else {
                playerSquad = SquadFactory.spawnDefaultPlayerSquad(state.getEngine());
                LOGGER.info("Spawned default player squad (no selection provided)");
            }

            GridSystem gridSystem = state.getEngine().getSystem(GridSystem.class);
            if (gridSystem != null) {
                for (Entity unit : playerSquad) {
                    PositionComponent pc = unit.getComponent(PositionComponent.class);
                    if (pc != null) {
                        gridSystem.setOccupant(pc.x, pc.y, unit);
                    }

                    RoleComponent roleComp = unit.getComponent(RoleComponent.class);
                    if (roleComp != null && roleComp.role != null) {
                        Texture texture = unitTextures.get(roleComp.role);
                        if (texture != null) {
                            unit.add(new SpriteComponent(texture));
                        }
                    }
                }
            }
        }

        this.gridRenderer = new GridRenderer(grid, 48, 20, 150);
        if (state.getEngine() != null) {
            this.gridRenderer.setHazardSystem(state.getEngine().getSystem(HazardSystem.class));
        }
        this.unitRenderer = new UnitRenderer(state, 48, gridRenderer);
        this.effectRenderer = new EffectRenderer(gridRenderer);
        this.statusEffectRenderer = new StatusEffectRenderer(state, 48, gridRenderer);
        state.setEffectRenderer(this.effectRenderer);

        this.gameUI = new GameUI(state, batch, font);

        this.upgradeUI = new UpgradeSelectionUI(batch, font);

        this.gameOverUI = new GameOverUI(batch, font);

        this.settingsUI = new SettingsUI(batch, font, game.getAudioManager());

        this.settingsUI.setInGame(true, this::quitToMainMenu);

        state.addListener(new GameState.GameStateListener() {
            @Override
            public void onVictory(GameState s) {
            }

            @Override
            public void onDefeat(GameState s) {
                handleGameOver();
            }
        });

        GridSystem gridSystem = state.getEngine() != null ? state.getEngine().getSystem(GridSystem.class) : null;
        this.waveSpawner = new WaveSpawner(state, gridSystem, grid);
        this.waveSpawner.startFirstWave();
        this.gameUI.setWaveSpawner(this.waveSpawner);

        assignSpritesToEnemies();

        gridRenderer.clearMovementMask();

        this.lastObservedTurnNumber = this.state.getTurnNumber();
        this.lastObservedPlayerTurn = this.state.isPlayerTurn();
    }

    @Override
    public void show() { }

    @Override
    public void render(float delta) {
        if (disposed) {
            return;
        }

        if (effectRenderer != null) {
            effectRenderer.update(delta);
        }

        if (settingsOpen) {
            handleSettingsInput();
            renderScene();

            uiViewport.apply();
            uiCamera.update();
            batch.setProjectionMatrix(uiCamera.combined);

            settingsUI.render();
            return;
        }

        if (gameOver) {
            handleGameOverInput();
            renderScene();

            uiViewport.apply();
            uiCamera.update();
            batch.setProjectionMatrix(uiCamera.combined);

            gameOverUI.render();
            return;
        }

        handleSettingsToggleInput();
        handleTurnAdvanceInput();
        handleDeselectInput();
        handleUpgradeSelectionInput();
        handleAbilityHotkeyInput();

        boolean showingUpgrades = waveSpawner != null && waveSpawner.isWaitingForUpgradeSelection();

        if (!showingUpgrades) {
            gridRenderer.update();
            handleClickInput();
            detectTurnChangeAndRefresh();
            updateSelectedUnitMaskIfNeeded();
        } else {
            upgradeUI.updateHover(Gdx.input.getX(), Gdx.input.getY());
            handleUpgradeClickInput();
        }

        if (waveSpawner != null) {
            waveSpawner.update();
        }

        gameUI.setSelectedEntity(selectedEntity);

        renderScene();

        if (showingUpgrades) {
            upgradeUI.render();
        } else {
            gameUI.render();
        }
    }

    private void handleTurnAdvanceInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            var tm = state.getTurnManager();
            if (tm != null) tm.endTurn();
        }
    }

    private void handleDeselectInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
            if (abilityTargetingMode) {
                cancelAbilityTargeting();
            } else {
                clearSelection();
            }
        }
    }

    private void handleUpgradeSelectionInput() {
        if (waveSpawner == null || !waveSpawner.isWaitingForUpgradeSelection()) {
            return;
        }

        var upgradeManager = waveSpawner.getUpgradeManager();
        if (upgradeManager != null) {
            var choices = upgradeManager.getCurrentChoices();
            if (choices != null && !choices.isEmpty()) {
                upgradeUI.setUpgradeChoices(waveSpawner.getCurrentWave(), choices);
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.Q)) {
            selectUpgrade(0);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            selectUpgrade(1);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            selectUpgrade(2);
        }
    }

    /**
     * Handle mouse clicks on upgrade cards
     */
    private void handleUpgradeClickInput() {
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            return;
        }

        int hoveredIndex = upgradeUI.updateHover(Gdx.input.getX(), Gdx.input.getY());
        if (hoveredIndex >= 0) {
            selectUpgrade(hoveredIndex);
        }
    }

    /**
     * Select an upgrade by index and continue to next wave
     */
    private void selectUpgrade(int index) {
        if (waveSpawner == null) return;

        var upgradeManager = waveSpawner.getUpgradeManager();
        if (upgradeManager != null) {
            var choices = upgradeManager.getCurrentChoices();
            if (choices != null && index >= 0 && index < choices.size()) {
                playClickSound();

                waveSpawner.selectUpgradeAndContinue(index);
                LOGGER.info("Selected upgrade: " + choices.get(index).getName());

                assignSpritesToEnemies();
            }
        }
    }

    /**
     * Assign sprites to all enemies based on their EnemyType.
     * Called after wave spawns to attach SpriteComponents.
     */
    private void assignSpritesToEnemies() {
        if (state == null || state.getEngine() == null) return;

        List<Entity> enemies = state.getUnitsByFaction(FactionComponent.Faction.ENEMY);
        for (Entity enemy : enemies) {
            if (enemy == null) continue;

            if (enemy.getComponent(SpriteComponent.class) != null) {
                continue;
            }

            EnemyTypeComponent typeComp = enemy.getComponent(EnemyTypeComponent.class);
            if (typeComp != null && typeComp.enemyType != null) {
                Texture texture = enemyTextures.get(typeComp.enemyType);
                if (texture != null) {
                    enemy.add(new SpriteComponent(texture));
                }
            }
        }
    }

    /**
     * Handle game over event - update high score and show game over UI
     */
    private void handleGameOver() {
        if (gameOver) return;

        gameOver = true;
        LOGGER.info("Game Over!");

        ScoringSystem scoringSystem =
            state.getEngine() != null ? state.getEngine().getSystem(ScoringSystem.class) : null;

        if (scoringSystem != null) {
            ScoreComponent scoreData = scoringSystem.getScoreComponent();
            int currentWave = waveSpawner != null ? waveSpawner.getCurrentWave() : 1;

            highScoreManager.updateHighWave(currentWave);

            int highScore = highScoreManager.getHighScore();

            gameOverUI.setGameOverData(scoreData, currentWave, highScore);
        }
    }

    /**
     * Handle input during game over screen
     */
    private void handleGameOverInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            playClickSound();
            restartGame();
            return;
        }

        uiTouchPoint.set(Gdx.input.getX(), Gdx.input.getY(), 0);
        uiViewport.unproject(uiTouchPoint);

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            gameOverUI.updateHover(uiTouchPoint.x, uiTouchPoint.y);
            if (gameOverUI.isRestartClicked(uiTouchPoint.x, uiTouchPoint.y)) {
                playClickSound();
                restartGame();
            }
        } else {
            gameOverUI.updateHover(uiTouchPoint.x, uiTouchPoint.y);
        }
    }

    /**
     * Handle ESC key to toggle settings menu
     */
    private void handleSettingsToggleInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            settingsOpen = true;
            playClickSound();
        }
    }

    /**
     * Handle input during settings screen
     */
    private void handleSettingsInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            settingsOpen = false;
            playClickSound();
            return;
        }

        uiTouchPoint.set(Gdx.input.getX(), Gdx.input.getY(), 0);
        uiViewport.unproject(uiTouchPoint);

        boolean leftButtonPressed = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean leftButtonDown = Gdx.input.isButtonPressed(Input.Buttons.LEFT);
        settingsUI.handleInput(uiTouchPoint.x, uiTouchPoint.y, leftButtonPressed, leftButtonDown);
    }

    /**
     * Restart the game by switching to a new CombatDemoScreen
     */
    private void restartGame() {
        LOGGER.info("Restarting game...");

        disposed = true;

        clearEntitiesFromEngine();

        if (!selectedSquadRoles.isEmpty()) {
            game.setScreen(new CombatDemoScreen(game, new ArrayList<>(selectedSquadRoles)));
        } else {
            game.setScreen(new CombatDemoScreen(game));
            LOGGER.info("Restarting with default squad");
        }
    }

    /**
     * Quit to main menu from in-game
     */
    private void quitToMainMenu() {
        LOGGER.info("Quitting to main menu...");
        playClickSound();

        disposed = true;

        clearEntitiesFromEngine();

        game.setScreen(new com.keystone.tactics.screens.MainMenuScreen(game));
    }

    /**
     * Clear all entities from the shared engine.
     * This must be called when leaving the screen to prevent entity carryover.
     */
    private void clearEntitiesFromEngine() {
        try {
            if (game != null && game.getEngine() != null) {
                com.badlogic.ashley.core.Engine engine = game.getEngine();
                LOGGER.info("Clearing all entities from engine...");

                com.badlogic.ashley.utils.ImmutableArray<Entity> entities = engine.getEntities();
                java.util.List<Entity> entitiesToRemove = new java.util.ArrayList<>();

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

    private void handleAbilityHotkeyInput() {
        if (selectedEntity == null) return;

        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) {
            activateAbilitySlot(0);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
            activateAbilitySlot(1);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
            activateAbilitySlot(2);
        }
    }

    private void activateAbilitySlot(int slotIndex) {
        if (selectedEntity == null) return;

        var abilityComp = selectedEntity.getComponent(AbilityComponent.class);
        if (abilityComp == null || abilityComp.abilities == null) return;

        if (slotIndex < 0 || slotIndex >= abilityComp.abilities.size()) return;

        var ability = abilityComp.abilities.get(slotIndex);
        if (ability == null) return;

        if (!ability.canUse(selectedEntity, state)) {
            LOGGER.fine("Ability cannot be used");
            return;
        }

        enterAbilityTargetingMode(ability);
    }

    private void enterAbilityTargetingMode(Ability ability) {
        pendingAbility = ability;
        abilityTargetingMode = true;

        if (gridRenderer != null) {
            gridRenderer.clearMovementMask();
        }

        if (selectedEntity != null && ability != null) {
            var validTargets = ability.getValidTargets(selectedEntity, state);
            if (validTargets != null && !validTargets.isEmpty()) {
                boolean[][] rangeMask = new boolean[grid.getWidth()][grid.getHeight()];

                for (Target target : validTargets) {
                    if (target != null) {
                        int targetX = -1;
                        int targetY = -1;

                        Integer coordX = target.getX();
                        Integer coordY = target.getY();

                        if (coordX != null && coordY != null) {
                            targetX = coordX;
                            targetY = coordY;
                        } else if (target.entity() != null) {
                            var targetPos = target.entity().getComponent(PositionComponent.class);
                            if (targetPos != null) {
                                targetX = targetPos.x;
                                targetY = targetPos.y;
                            }
                        }

                        if (targetX >= 0 && targetY >= 0 &&
                            targetX < grid.getWidth() && targetY < grid.getHeight()) {
                            rangeMask[targetX][targetY] = true;
                        }
                    }
                }

                gridRenderer.setAbilityRangeMask(rangeMask);
            }
        }
    }

    private void cancelAbilityTargeting() {
        pendingAbility = null;
        abilityTargetingMode = false;

        if (gridRenderer != null) {
            gridRenderer.clearAbilityRangeMask();
        }

        if (selectedEntity != null) {
            var sc = selectedEntity.getComponent(StatsComponent.class);
            int ap = sc != null ? sc.currentAP : 0;
            int[] start = startCoordsForEntity(selectedEntity);
            ReachabilityData data = computeReachableWithCost(start, ap);
            if (gridRenderer != null) {
                gridRenderer.setMovementMask(data.reachable, data.apCost);
            }
        }

        LOGGER.fine("Cancelled ability targeting");
    }

    private void handleClickInput() {
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            int clickX = gridRenderer.getHoveredX();
            int clickY = gridRenderer.getHoveredY();
            handleMapClick(clickX, clickY);
        }
    }

    private void detectTurnChangeAndRefresh() {
        if (!checkAndUpdateTurnObservables()) return;
        boolean currentPlayerTurn = lastObservedPlayerTurn;

        if (selectedEntity == null) {
            state.syncAllUnitsAPToEcs(currentPlayerTurn);
            pendingMove = false;
            return;
        }

        refreshSelectionForActiveSide(currentPlayerTurn);
    }

    private boolean checkAndUpdateTurnObservables() {
        int currentTurn = state.getTurnNumber();
        boolean currentPlayerTurn = state.isPlayerTurn();
        if (currentTurn == lastObservedTurnNumber && currentPlayerTurn == lastObservedPlayerTurn) return false;
        lastObservedTurnNumber = currentTurn;
        lastObservedPlayerTurn = currentPlayerTurn;
        return true;
    }

    private void refreshSelectionForActiveSide(boolean currentPlayerTurn) {
        boolean belongsToActiveSide = false;
        if (selectedEntity != null) {
            var ents = state.getUnitsByFaction(currentPlayerTurn ? FactionComponent.Faction.PLAYER : FactionComponent.Faction.ENEMY);
            belongsToActiveSide = ents.contains(selectedEntity);
        }
        if (!belongsToActiveSide) {
            selectedEntity = null;
            gridRenderer.clearMovementMask();
            gridRenderer.clearSelectedTile();
            return;
        }

        var sc = selectedEntity.getComponent(StatsComponent.class);
        int ap = sc != null ? sc.currentAP : 0;
        int[] start = startCoordsForEntity(selectedEntity);
        ReachabilityData data = computeReachableWithCost(start, ap);
        gridRenderer.setMovementMask(data.reachable, data.apCost);
        PositionComponent pc = selectedEntity.getComponent(PositionComponent.class);
        lastComputedX = pc != null ? pc.x : -1;
        lastComputedY = pc != null ? pc.y : -1;
        lastComputedAP = ap;
        state.syncAllUnitsAPToEcs(currentPlayerTurn);
        pendingMove = false;
    }

    private void updateSelectedUnitMaskIfNeeded() {
        if (selectedEntity == null) return;

        if (pendingMove) {
            PositionComponent pc = selectedEntity.getComponent(PositionComponent.class);
            if (pc != null && pc.x == pendingTargetX && pc.y == pendingTargetY) {
                pendingMove = false;
                gridRenderer.setSelectedTile(pc.x, pc.y);
                var sc = selectedEntity.getComponent(StatsComponent.class);
                int ap = sc != null ? sc.currentAP : 0;

                if (ap <= 0) {
                    clearSelection();
                    return;
                }

                ReachabilityData data = computeReachableWithCost(new int[]{pc.x, pc.y}, ap);
                gridRenderer.setMovementMask(data.reachable, data.apCost);
                lastComputedX = pc.x;
                lastComputedY = pc.y;
                lastComputedAP = ap;
            }
            return;
        }

        PositionComponent pc = selectedEntity.getComponent(PositionComponent.class);
        if (pc == null) return;
        var sc = selectedEntity.getComponent(StatsComponent.class);
        int curAP = sc != null ? sc.currentAP : 0;

        if (curAP <= 0) {
            clearSelection();
            return;
        }

        int curX = pc.x;
        int curY = pc.y;
        if (curX != lastComputedX || curY != lastComputedY || curAP != lastComputedAP) {
            gridRenderer.setSelectedTile(curX, curY);
            ReachabilityData data = computeReachableWithCost(new int[]{curX, curY}, curAP);
            gridRenderer.setMovementMask(data.reachable, data.apCost);
            lastComputedX = curX;
            lastComputedY = curY;
            lastComputedAP = curAP;
        }
    }

    private void renderScene() {
        try {
            Gdx.gl.glClearColor(0.039f, 0.039f, 0.039f, 1f);
            Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
            gridRenderer.render();
            unitRenderer.render(batch, font, gridRenderer.getSelectedX(), gridRenderer.getSelectedY());

            if (statusEffectRenderer != null) {
                statusEffectRenderer.render(batch, font);
            }

            if (effectRenderer != null) {
                effectRenderer.render();
            }

            if (effectRenderer != null) {
                batch.begin();
                effectRenderer.renderText(batch, font);
                batch.end();
            }
        } catch (Exception e) {
            LOGGER.warning("Rendering error (recovered): " + e.getMessage());
        }
    }

    private void handleMapClick(int clickX, int clickY) {
        if (clickX < 0 || clickY < 0) return;

        if (abilityTargetingMode && pendingAbility != null) {
            useAbilityOnTarget(clickX, clickY);
            return;
        }

        if (clickingOnSelectedUnit(clickX, clickY)) {
            clearSelection();
            return;
        }

        if (handleActionOnSelected(clickX, clickY)) return;
        if (selectOccupantAt(clickX, clickY)) return;
        if (selectGridEntityAt(clickX, clickY)) return;

        clearSelection();
    }

    private void useAbilityOnTarget(int targetX, int targetY) {
        if (selectedEntity == null || pendingAbility == null) {
            cancelAbilityTargeting();
            return;
        }

        Target target = createTargetAt(targetX, targetY);

        var validTargets = pendingAbility.getValidTargets(selectedEntity, state);
        if (validTargets == null || !isTargetValid(target, validTargets)) {
            cancelAbilityTargeting();
            return;
        }

        selectedEntity.add(new AbilityIntentComponent(
            pendingAbility, target));

        cancelAbilityTargeting();
    }

    private boolean isTargetValid(Target target,
                                  List<Target> validTargets) {
        if (target == null || validTargets == null) return false;

        Entity targetEntity = target.entity();
        Integer targetX = target.getX();
        Integer targetY = target.getY();

        for (var validTarget : validTargets) {
            if (validTarget == null) continue;

            if (targetEntity != null && validTarget.entity() == targetEntity) {
                return true;
            }

            if (targetEntity == null && validTarget.entity() == null) {
                Integer validX = validTarget.getX();
                Integer validY = validTarget.getY();
                if (targetX != null && targetY != null &&
                    targetX.equals(validX) && targetY.equals(validY)) {
                    return true;
                }
            }
        }

        return false;
    }

    private Target createTargetAt(int x, int y) {
        boolean expectsTileTargets = false;
        if (pendingAbility != null && selectedEntity != null) {
            var validTargets = pendingAbility.getValidTargets(selectedEntity, state);
            if (validTargets != null && !validTargets.isEmpty()) {
                expectsTileTargets = validTargets.getFirst().entity() == null;
            }
        }

        Entity entityAtPos = getTileOccupantFromGridSystem(x, y);

        if (expectsTileTargets) {
            return new TileTarget(x, y);
        } else if (entityAtPos != null) {
            return new UnitTarget(entityAtPos);
        } else {
            return new TileTarget(x, y);
        }
    }

    private boolean clickingOnSelectedUnit(int clickX, int clickY) {
        Entity activeEnt = getSelectedEntity();
        if (activeEnt == null) return false;
        var pc = activeEnt.getComponent(PositionComponent.class);
        if (pc == null) return false;
        return pc.x == clickX && pc.y == clickY;
    }

    private boolean handleActionOnSelected(int clickX, int clickY) {
        Entity activeEnt = getSelectedEntity();
        if (activeEnt == null) return false;
        var pc = activeEnt.getComponent(PositionComponent.class);
        if (pc == null) return false;
        int selX = pc.x;
        int selY = pc.y;
        if (selX >= 0 && selY >= 0 && (clickX != selX || clickY != selY)) {
            processSelectedUnitClick(clickX, clickY);
            return true;
        }
        return false;
    }

    private boolean selectOccupantAt(int x, int y) {
        Entity occupant = getTileOccupantFromGridSystem(x, y);
        if (occupant != null) {
            selectEntity(occupant);
            return true;
        }
        return false;
    }

    private boolean selectGridEntityAt(int x, int y) {
        Entity gridEntity = getEntityAtGrid(x, y);
        if (gridEntity == null) return false;
        var stats = gridEntity.getComponent(StatsComponent.class);
        if (stats == null) return false;
        selectEntity(gridEntity);
        return true;
    }

    private Entity getTileOccupantFromGridSystem(int x, int y) {
        var engine = state.getEngine();
        if (engine == null) return null;
        GridSystem gs = engine.getSystem(GridSystem.class);
        if (gs == null) return null;
        Entity tileEnt = gs.getTileEntity(x, y);
        if (tileEnt == null) return null;
        var oc = tileEnt.getComponent(OccupancyComponent.class);
        return (oc != null) ? oc.occupant : null;
    }

    private Entity getEntityAtGrid(int x, int y) {
        try {
            Optional<Entity> oe = grid.getEntityAt(x, y);
            if (oe.isPresent()) return oe.get();
        } catch (Exception _) { }
        return null;
    }

    private void processSelectedUnitClick(int clickX, int clickY) {
        var ent = getSelectedEntity();
        int currentAP = getCurrentAP(ent);

        if (currentAP <= 0) {
            if (LOGGER.isLoggable(Level.FINE)) LOGGER.fine(String.format("Click ignored - unit has no AP: %s currentAP=%d", ent, currentAP));
            return;
        }

        if (!isTargetReachable(clickX, clickY, currentAP)) {
            if (LOGGER.isLoggable(Level.FINE)) LOGGER.fine(String.format("Click ignored - tile not reachable: (%d,%d) for unit=%s", clickX, clickY, ent));
            return;
        }

        performMoveOrIntent(ent, clickX, clickY);
    }

    private Entity getSelectedEntity() { return selectedEntity; }

    private int getCurrentAP(Entity ent) {
        if (ent == null) return -1;
        var sc = ent.getComponent(StatsComponent.class);
        return sc != null ? sc.currentAP : -1;
    }

    private boolean isTargetReachable(int tx, int ty, int currentAP) {
        PositionComponent pc = selectedEntity != null ? selectedEntity.getComponent(PositionComponent.class) : null;
        int sx = pc != null ? pc.x : -1;
        int sy = pc != null ? pc.y : -1;
        ReachabilityData data = computeReachableWithCost(new int[]{sx, sy}, currentAP);
        gridRenderer.setMovementMask(data.reachable, data.apCost);
        return gridRenderer.isTileReachable(tx, ty);
    }

    private void performMoveOrIntent(Entity ent, int tx, int ty) {
        if (ent == null) return;
        state.moveEntity(ent, tx, ty);
        pendingMove = true;
        pendingTargetX = tx;
        pendingTargetY = ty;
        if (LOGGER.isLoggable(Level.FINE)) LOGGER.fine(String.format("Issued ECS move intent for entity=%s target=(%d,%d)", ent, tx, ty));
    }

    private void selectEntity(Entity ent) {
        if (ent == null) return;
        selectedEntity = ent;

        var sc = ent.getComponent(StatsComponent.class);
        int ap = sc != null ? sc.currentAP : 0;
        int[] start = startCoordsForEntity(ent);
        ReachabilityData data = computeReachableWithCost(start, ap);
        gridRenderer.setMovementMask(data.reachable, data.apCost);

        PositionComponent pc = ent.getComponent(PositionComponent.class);
        lastComputedX = pc != null ? pc.x : -1;
        lastComputedY = pc != null ? pc.y : -1;
        lastComputedAP = ap;
    }

    private void clearSelection() {
        selectedEntity = null;
        gridRenderer.clearMovementMask();
        gridRenderer.clearAbilityRangeMask();
    }

    private int[] startCoordsForEntity(Entity ent) {
        if (ent == null) return new int[]{-1, -1};
        var pc = ent.getComponent(PositionComponent.class);
        if (pc != null) return new int[]{pc.x, pc.y};
        return new int[]{-1, -1};
    }

    /**
         * Container class to hold both reachability and AP cost data.
         */
        private record ReachabilityData(boolean[][] reachable, int[][] apCost) {
    }

    /**
     * Compute reachable tiles and their AP costs using BFS.
     * Returns both a boolean mask of reachable tiles and an int mask of AP costs.
     */
    private ReachabilityData computeReachableWithCost(int[] start, int maxAP) {
        int startX = Math.max(0, start[0]);
        int startY = Math.max(0, start[1]);
        int w = grid.getWidth();
        int h = grid.getHeight();
        boolean[][] visited = new boolean[w][h];
        boolean[][] reachable = new boolean[w][h];
        int[][] apCost = new int[w][h];

        if (maxAP <= 0) {
            return new ReachabilityData(reachable, apCost);
        }

        int maxSteps = maxAP * 2;

        Queue<int[]> q = new LinkedList<>();
        q.add(new int[]{startX, startY, 0});
        visited[startX][startY] = true;
        reachable[startX][startY] = true;
        apCost[startX][startY] = 0;

        while (!q.isEmpty()) {
            int[] cur = q.poll();
            int cx = cur[0];
            int cy = cur[1];
            int steps = cur[2];
            if (steps >= maxSteps) continue;

            for (int[] d : neighborDirs()) {
                int nx = cx + d[0];
                int ny = cy + d[1];
                if (!inBounds(nx, ny, w, h) || visited[nx][ny]) continue;
                visited[nx][ny] = true;

                boolean walkable = isWalkable(nx, ny);
                boolean occupied = isOccupiedByOther(nx, ny, startX, startY);

                if (walkable && !occupied) {
                    int newSteps = steps + 1;
                    reachable[nx][ny] = true;
                    apCost[nx][ny] = (newSteps + 1) / 2;
                    q.add(new int[]{nx, ny, newSteps});
                }
            }
        }

        return new ReachabilityData(reachable, apCost);
    }

    private int[][] neighborDirs() { return new int[][]{{1,0},{-1,0},{0,1},{0,-1}}; }
    private boolean inBounds(int x, int y, int w, int h) { return x >= 0 && y >= 0 && x < w && y < h; }

    private boolean isWalkable(int x, int y) {
        if (state != null && state.getEngine() != null) {
            GridSystem gs = state.getEngine().getSystem(GridSystem.class);
            if (gs != null) {
                Entity tileEntity = gs.getTileEntity(x, y);
                if (tileEntity != null) {
                    TileComponent tc = tileEntity.getComponent(TileComponent.class);
                    if (tc != null) {
                        return tc.walkable;
                    }
                }
            }
        }

        Optional<Tile> t = grid.getTile(x, y);
        return t.isPresent() && t.get().walkable();
    }

    private boolean isOccupiedByOther(int x, int y, int startX, int startY) {
        try {
            Optional<Entity> oe = grid.getEntityAt(x, y);
            return oe.isPresent() && !(x == startX && y == startY);
        } catch (Exception _) { }
        return false;
    }


    /**
     * Play UI click sound effect.
     */
    private void playClickSound() {
        try {
            if (game != null && game.getAudioManager() != null) {
                game.getAudioManager().play(AudioManager.SoundEffect.CLICK);
            }
        } catch (Exception ex) {
            LOGGER.fine("Failed to play click sound: " + ex.getMessage());
        }
    }

    @Override
    public void resize(int width, int height) {
        if (uiViewport != null) {
            uiViewport.update(width, height, true);
            uiCamera.position.set(UI_VIRTUAL_WIDTH / 2f, UI_VIRTUAL_HEIGHT / 2f, 0);
            uiCamera.update();
        }
    }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }

    @Override
    public void dispose() {
        disposed = true;

        LOGGER.info("CombatDemoScreen disposing resources...");

        try {
            if (batch != null) batch.dispose();
        } catch (Exception e) {
            LOGGER.warning("Error disposing batch: " + e.getMessage());
        }

        try {
            if (font != null) font.dispose();
        } catch (Exception e) {
            LOGGER.warning("Error disposing font: " + e.getMessage());
        }

        try {
            if (gridRenderer != null) gridRenderer.dispose();
        } catch (Exception e) {
            LOGGER.warning("Error disposing gridRenderer: " + e.getMessage());
        }

        try {
            if (unitRenderer != null) unitRenderer.dispose();
        } catch (Exception e) {
            LOGGER.warning("Error disposing unitRenderer: " + e.getMessage());
        }

        try {
            if (effectRenderer != null) effectRenderer.dispose();
        } catch (Exception e) {
            LOGGER.warning("Error disposing effectRenderer: " + e.getMessage());
        }

        try {
            if (statusEffectRenderer != null) statusEffectRenderer.dispose();
        } catch (Exception e) {
            LOGGER.warning("Error disposing statusEffectRenderer: " + e.getMessage());
        }

        try {
            if (gameUI != null) gameUI.dispose();
        } catch (Exception e) {
            LOGGER.warning("Error disposing gameUI: " + e.getMessage());
        }

        try {
            if (upgradeUI != null) upgradeUI.dispose();
        } catch (Exception e) {
            LOGGER.warning("Error disposing upgradeUI: " + e.getMessage());
        }

        try {
            if (gameOverUI != null) gameOverUI.dispose();
        } catch (Exception e) {
            LOGGER.warning("Error disposing gameOverUI: " + e.getMessage());
        }

        try {
            if (settingsUI != null) settingsUI.dispose();
        } catch (Exception e) {
            LOGGER.warning("Error disposing settingsUI: " + e.getMessage());
        }

        disposeTextures(unitTextures, "texture");

        disposeTextures(enemyTextures, "enemy texture");
    }

    /**
     * Helper method to safely dispose of a map of textures.
     *
     * @param textureMap The map of textures to dispose
     * @param textureType Description of texture type for logging (e.g., "texture", "enemy texture")
     */
    private void disposeTextures(Map<?, Texture> textureMap, String textureType) {
        try {
            for (Texture texture : textureMap.values()) {
                if (texture != null) {
                    texture.dispose();
                }
            }
            textureMap.clear();
        } catch (Exception e) {
            LOGGER.warning(String.format("Error disposing %ss: %s", textureType, e.getMessage()));
        }
    }
}
