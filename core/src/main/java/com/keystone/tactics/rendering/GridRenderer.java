package com.keystone.tactics.rendering;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.keystone.tactics.interfaces.Grid;
import com.keystone.tactics.grids.Tile;
import com.keystone.tactics.systems.HazardSystem;
import com.keystone.tactics.components.HazardComponent;

import java.util.Optional;

/**
 * Simple grid renderer that draws a square grid using a ShapeRenderer.
 * - Draws each tile as a colored square.
 * - Highlights hovered tile (mouse) and selected tile (left-click).
 * - Renders hazard overlays (fire/explosion zones).
 * This is intentionally minimal and uses screen-space coordinates (pixels).
 */
public class GridRenderer {
    private final Grid grid;
    private final int cellSize;
    private int originX;
    private int originY;

    private final ShapeRenderer shapes;
    private HazardSystem hazardSystem;

    private int hoveredX = -1;
    private int hoveredY = -1;
    private int selectedX = -1;
    private int selectedY = -1;

    private boolean[][] movementMask = null;
    private int[][] movementCostMask = null;
    private boolean[][] abilityRangeMask = null;

    private final Color walkable = new Color(0.333f, 0.263f, 0.224f, 1f);
    private final Color blocked = new Color(0.4f, 0.4f, 0.4f, 1f);
    private final Color gridLine = new Color(0.294f, 0f, 0.510f, 1f);
    private final Color hoverColor = new Color(0f, 1f, 1f, 0.5f);
    private final Color selectColor = new Color(1f, 0.9f, 0.2f, 0.28f);
    private final Color selectOutline = new Color(1f, 0.9f, 0.2f, 1f);
    private final Color movement1APColor = new Color(0.2f, 0.8f, 0.3f, 0.35f);
    private final Color movement2APColor = new Color(1f, 1f, 0.2f, 0.30f);
    private final Color abilityRangeColor = new Color(1f, 0f, 1f, 0.4f);

    private final Color explosionHazardColor = new Color(1f, 0.271f, 0f, 0.6f); // #FF4500 - Orange for hazards
    private final Color fireHazardColor = new Color(1f, 0.5f, 0f, 0.5f); // Orange
    private final Color genericHazardColor = new Color(0.9f, 0.2f, 0.2f, 0.5f); // Red

    public GridRenderer(Grid grid, int cellSize, int originX, int originY) {
        this.grid = grid;
        this.cellSize = cellSize;
        this.originX = originX;
        this.originY = originY;
        this.shapes = (Gdx.gl != null) ? new ShapeRenderer() : null;
    }

    /**
     * Update the origin to center the grid in the current window.
     * Should be called when window is resized or each frame to handle dynamic sizing.
     */
    public void centerGrid() {
        if (grid == null) return;
        int screenWidth = Gdx.graphics.getWidth();
        int screenHeight = Gdx.graphics.getHeight();

        int gridWidth = grid.getWidth() * cellSize;
        int gridHeight = grid.getHeight() * cellSize;

        this.originX = (screenWidth - gridWidth) / 2;
        this.originY = (screenHeight - gridHeight) / 2;
    }

    /**
     * Get the current origin X coordinate (useful for other renderers).
     */
    public int getOriginX() {
        return originX;
    }

    /**
     * Get the current origin Y coordinate (useful for other renderers).
     */
    public int getOriginY() {
        return originY;
    }

    /**
     * Get the cell size in pixels (useful for other renderers).
     */
    public int getCellSize() {
        return cellSize;
    }

    /**
     * Set the hazard system to enable hazard rendering.
     */
    public void setHazardSystem(HazardSystem hazardSystem) {
        this.hazardSystem = hazardSystem;
    }

    /**
     * Call each frame to update hover/selection state based on input.
     */
    public void update() {
        updateHoverFromMouse();
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            if (hoveredX >= 0 && hoveredY >= 0) {
                selectedX = hoveredX;
                selectedY = hoveredY;
            } else {
                selectedX = -1;
                selectedY = -1;
            }
        }
    }

    private void updateHoverFromMouse() {
        int mx = Gdx.input.getX();
        int my = Gdx.input.getY();
        int wy = Gdx.graphics.getHeight() - my;

        int gx = (mx - originX) / cellSize;
        int gy = (wy - originY) / cellSize;

        if (grid == null) { hoveredX = -1; hoveredY = -1; return; }
        if (gx < 0 || gy < 0 || gx >= grid.getWidth() || gy >= grid.getHeight()) {
            hoveredX = -1;
            hoveredY = -1;
        } else {
            hoveredX = gx;
            hoveredY = gy;
        }
    }

    public void render() {
        if (grid == null) return;
        if (shapes == null) return;

        centerGrid();

        if (Gdx.graphics != null) {
            shapes.getProjectionMatrix().setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            shapes.updateMatrices();
        }

        renderTiles();
        renderHazards();
        renderMovementOverlay();
        renderAbilityRangeOverlay();
        renderOverlays();
        renderGridLinesAndOutline();
    }

    private void renderTiles() {
        try {
            shapes.begin(ShapeType.Filled);
            float cs = cellSize;
            int tileCount = 0;
            for (int x = 0; x < grid.getWidth(); x++) {
                for (int y = 0; y < grid.getHeight(); y++) {
                    Optional<Tile> t = grid.getTile(x, y);
                    Color c = t.isPresent() && t.get().walkable() ? walkable : blocked;
                    shapes.setColor(c);
                    float px = originX + x * cs;
                    float py = originY + y * cs;
                    shapes.rect(px, py, cs, cs);

                    tileCount++;
                    if (tileCount % 16 == 0) {
                        shapes.end();
                        shapes.begin(ShapeType.Filled);
                    }
                }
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

    private void renderHazards() {
        if (hazardSystem == null) return;

        try {
            shapes.begin(ShapeType.Filled);
            float cs = cellSize;
            int tileCount = 0;

            for (int x = 0; x < grid.getWidth(); x++) {
                for (int y = 0; y < grid.getHeight(); y++) {
                    HazardComponent hazard = hazardSystem.getHazard(x, y);
                    if (hazard != null) {
                        // Choose color based on hazard type
                        Color hazardColor;
                        if (hazard.type == HazardComponent.HazardType.EXPLOSION) {
                            hazardColor = explosionHazardColor;
                        } else if (hazard.type == HazardComponent.HazardType.FIRE) {
                            hazardColor = fireHazardColor;
                        } else {
                            hazardColor = genericHazardColor;
                        }

                        shapes.setColor(hazardColor);
                        float px = originX + x * cs;
                        float py = originY + y * cs;
                        shapes.rect(px, py, cs, cs);

                        tileCount++;
                        if (tileCount % 16 == 0) {
                            shapes.end();
                            shapes.begin(ShapeType.Filled);
                        }
                    }
                }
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

    private void renderMovementOverlay() {
        if (movementMask == null) return;
        try {
            shapes.begin(ShapeType.Filled);
            float cs = cellSize;
            int tileCount = 0;
            for (int x = 0; x < grid.getWidth(); x++) {
                for (int y = 0; y < grid.getHeight(); y++) {
                    if (movementMask[x][y]) {
                        Color tileColor = movement1APColor;
                        if (movementCostMask != null && movementCostMask[x][y] >= 2) {
                            tileColor = movement2APColor;
                        }
                        shapes.setColor(tileColor);
                        float px = originX + x * cs;
                        float py = originY + y * cs;
                        shapes.rect(px, py, cs, cs);

                        tileCount++;
                        if (tileCount % 16 == 0) {
                            shapes.end();
                            shapes.begin(ShapeType.Filled);
                        }
                    }
                }
            }
            shapes.end();
        } catch (Exception _) {
            try {
                shapes.end();
            } catch (Exception _) {
                // Already ended or failed
            }
        }
    }

    private void renderAbilityRangeOverlay() {
        if (abilityRangeMask == null) return;
        try {
            shapes.begin(ShapeType.Filled);
            float cs = cellSize;
            int tileCount = 0;
            for (int x = 0; x < grid.getWidth(); x++) {
                for (int y = 0; y < grid.getHeight(); y++) {
                    if (abilityRangeMask[x][y]) {
                        shapes.setColor(abilityRangeColor);
                        float px = originX + x * cs;
                        float py = originY + y * cs;
                        shapes.rect(px, py, cs, cs);

                        tileCount++;
                        if (tileCount % 16 == 0) {
                            shapes.end();
                            shapes.begin(ShapeType.Filled);
                        }
                    }
                }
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

    private void renderOverlays() {
        try {
            shapes.begin(ShapeType.Filled);
            float cs = cellSize;
            if (hoveredX >= 0 && hoveredY >= 0) {
                shapes.setColor(hoverColor);
                float px = originX + hoveredX * cs;
                float py = originY + hoveredY * cs;
                shapes.rect(px, py, cs, cs);
            }

            if (selectedX >= 0 && selectedY >= 0) {
                shapes.setColor(selectColor);
                float px = originX + selectedX * cs;
                float py = originY + selectedY * cs;
                shapes.rect(px, py, cs, cs);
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

    private void renderGridLinesAndOutline() {
        try {
            shapes.begin(ShapeType.Line);
            shapes.setColor(gridLine);
            float cs = cellSize;
            for (int x = 0; x <= grid.getWidth(); x++) {
                float sx = originX + x * cs;
                shapes.line(sx, originY, sx, originY + grid.getHeight() * cs);
            }
            for (int y = 0; y <= grid.getHeight(); y++) {
                float sy = originY + y * cs;
                shapes.line(originX, sy, originX + grid.getWidth() * cs, sy);
            }

            if (selectedX >= 0 && selectedY >= 0) {
                shapes.setColor(selectOutline);
                float sx = originX + selectedX * cs;
                float sy = originY + selectedY * cs;
                shapes.rect(sx, sy, cs, cs);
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

    /**
     * Provide a movement mask with AP cost information to highlight reachable tiles with different colors.
     * The mask should be sized [grid.getWidth()][grid.getHeight()].
     * costMask contains the AP cost to reach each tile (0 = unreachable, 1 = 1 AP, 2 = 2 AP, etc.)
     */
    public void setMovementMask(boolean[][] mask, int[][] costMask) {
        if (mask == null || costMask == null) {
            this.movementMask = null;
            this.movementCostMask = null;
            return;
        }
        int w = grid.getWidth();
        int h = grid.getHeight();
        if (mask.length != w || costMask.length != w) {
            this.movementMask = null;
            this.movementCostMask = null;
            return;
        }

        this.movementMask = new boolean[w][h];
        for (int x = 0; x < w; x++) {
            int rowLen = Math.min(mask[x].length, h);
            System.arraycopy(mask[x], 0, this.movementMask[x], 0, rowLen);
        }

        this.movementCostMask = new int[w][h];
        for (int x = 0; x < w; x++) {
            int rowLen = Math.min(costMask[x].length, h);
            System.arraycopy(costMask[x], 0, this.movementCostMask[x], 0, rowLen);
        }
    }

    public void clearMovementMask() {
        this.movementMask = null;
        this.movementCostMask = null;
    }

    /**
     * Set ability range mask to highlight valid ability target tiles.
     * The mask should be sized [grid.getWidth()][grid.getHeight()].
     */
    public void setAbilityRangeMask(boolean[][] mask) {
        if (mask == null) {
            this.abilityRangeMask = null;
            return;
        }
        int w = grid.getWidth();
        int h = grid.getHeight();
        if (mask.length != w) {
            this.abilityRangeMask = null;
            return;
        }
        this.abilityRangeMask = new boolean[w][h];
        for (int x = 0; x < w; x++) {
            int rowLen = Math.min(mask[x].length, h);
            System.arraycopy(mask[x], 0, this.abilityRangeMask[x], 0, rowLen);
        }
    }

    /**
     * Clear ability range mask.
     */
    public void clearAbilityRangeMask() {
        this.abilityRangeMask = null;
    }

    /**
     * Return true when the given tile is in the current movement mask.
     */
    public boolean isTileReachable(int x, int y) {
        if (movementMask == null) return false;
        if (x < 0 || y < 0 || x >= grid.getWidth() || y >= grid.getHeight()) return false;
        return movementMask[x][y];
    }

    /**
     * Set the selected tile programmatically (useful when selection should follow a unit).
     */
    public void setSelectedTile(int x, int y) {
        if (x < 0 || y < 0 || grid == null) { selectedX = -1; selectedY = -1; return; }
        if (x >= grid.getWidth() || y >= grid.getHeight()) { selectedX = -1; selectedY = -1; return; }
        selectedX = x; selectedY = y;
    }

    /**
     * Clear any programmatic selection (user hover/selection remains independent).
     */
    public void clearSelectedTile() {
        selectedX = -1; selectedY = -1;
    }

    public int getHoveredX() { return hoveredX; }
    public int getHoveredY() { return hoveredY; }
    public int getSelectedX() { return selectedX; }
    public int getSelectedY() { return selectedY; }

    public void dispose() {
        if (shapes != null) {
            try {
                shapes.dispose();
            } catch (Exception _) {
                // Already disposed or failed - ignore
            }
        }
    }
}
