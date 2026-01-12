package com.keystone.tactics.systems;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.HazardComponent;
import com.keystone.tactics.components.TileComponent;
import com.keystone.tactics.grids.GridPosition;
import com.keystone.tactics.grids.SimpleGrid;
import com.keystone.tactics.grids.Tile;
import com.keystone.tactics.interfaces.Grid;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

/**
 * Procedural layout generator for wave-based arena layouts.
 * Generates walls and hazards with density scaling based on wave number.
 *
 * Design Philosophy:
 * - Fresh layouts keep each wave unpredictable
 * - Density caps prevent overwhelming the 8x8 arena
 * - Safe zones ensure player can deploy squad
 * - Walls create tactical positioning opportunities
 * - Hazards add environmental danger
 */
public class LayoutGenerator {
    private static final Logger LOGGER = Logger.getLogger(LayoutGenerator.class.getName());

    private static final int MAX_WALL_DENSITY_PERCENT = 15;
    private static final int MAX_HAZARD_DENSITY_PERCENT = 20;
    private static final int SPAWN_ZONE_TOP = 2;
    private static final int SPAWN_ZONE_BOTTOM = 2;
    private static final int MAX_GENERATION_ATTEMPTS = 10;
    private static final int MIN_REACHABLE_PERCENT = 80;

    private final Random random;
    private final GridSystem gridSystem;
    private final HazardSystem hazardSystem;
    private final Grid grid;

    /**
     * Create a layout generator with a seeded random for reproducibility.
     *
     * @param gridSystem Reference to GridSystem for tile manipulation
     * @param hazardSystem Reference to HazardSystem for hazard creation
     * @param grid The underlying grid (for bounds checking)
     * @param seed Random seed for reproducible layouts
     */
    public LayoutGenerator(GridSystem gridSystem, HazardSystem hazardSystem, Grid grid, long seed) {
        this.gridSystem = gridSystem;
        this.hazardSystem = hazardSystem;
        this.grid = grid;
        this.random = new Random(seed);
    }

    /**
     * Create a layout generator with random seed.
     */
    public LayoutGenerator(GridSystem gridSystem, HazardSystem hazardSystem, Grid grid) {
        this(gridSystem, hazardSystem, grid, System.currentTimeMillis());
    }

    /**
     * Generate a new layout for the specified wave.
     * Clears existing walls/hazards and creates new ones.
     * Validates connectivity and regenerates if necessary.
     *
     * @param waveNumber Current wave number (affects density)
     */
    public void generateLayout(int waveNumber) {
        int attempt = 0;
        boolean valid = false;

        while (!valid && attempt < MAX_GENERATION_ATTEMPTS) {
            attempt++;

            clearLayout();

            int wallCount = calculateWallCount(waveNumber);
            int hazardCount = calculateHazardCount(waveNumber);

            generateWalls(wallCount);

            if (validateConnectivity()) {
                valid = true;

                generateHazards(hazardCount, waveNumber);
            }
        }

        if (!valid) {
            int hazardCount = calculateHazardCount(waveNumber);
            generateHazards(hazardCount, waveNumber);
        }
    }

    /**
     * Clear all walls and hazards from the grid.
     */
    public void clearLayout() {
        if (grid == null || gridSystem == null) return;

        int width = grid.getWidth();
        int height = grid.getHeight();

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                Entity tileEntity = gridSystem.getTileEntity(x, y);
                if (tileEntity != null) {
                    TileComponent tc = tileEntity.getComponent(TileComponent.class);
                    if (tc != null) {
                        tc.walkable = true;
                        tc.movementCost = 1.0;

                        tc.removeTag(TileComponent.TAG_WALL);
                        tc.removeTag(TileComponent.TAG_HAZARD);
                    }
                }

                if (grid instanceof SimpleGrid simpleGrid) {
                    simpleGrid.setTile(x, y, new Tile(true));
                }
            }
        }

        if (hazardSystem != null) {
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    hazardSystem.removeHazard(x, y);
                }
            }
        }
    }

    /**
     * Calculate number of walls based on wave number.
     * Scales linearly up to a cap.
     */
    private int calculateWallCount(int waveNumber) {
        if (grid == null) return 0;

        int totalTiles = grid.getWidth() * grid.getHeight();
        int maxWalls = (totalTiles * MAX_WALL_DENSITY_PERCENT) / 100;

        int baseWalls = 2;
        int wallsPerWave = 1;
        int scaledWalls = baseWalls + (waveNumber - 1) * wallsPerWave;

        return Math.min(scaledWalls, maxWalls);
    }

    /**
     * Calculate number of hazards based on wave number.
     * Scales linearly up to a cap.
     */
    private int calculateHazardCount(int waveNumber) {
        if (grid == null) return 0;

        int totalTiles = grid.getWidth() * grid.getHeight();
        int maxHazards = (totalTiles * MAX_HAZARD_DENSITY_PERCENT) / 100;

        int baseHazards = 1;
        int hazardsPerWave = 1;
        int scaledHazards = baseHazards + (waveNumber - 1) * hazardsPerWave;

        return Math.min(scaledHazards, maxHazards);
    }

    /**
     * Generate walls in tactical positions.
     * Uses patterns to create interesting cover scenarios.
     */
    private void generateWalls(int wallCount) {
        if (grid == null || gridSystem == null || wallCount <= 0) return;
        List<GridPosition> candidates = getCandidatePositions();

        shuffleList(candidates);

        int wallsPlaced = 0;
        int attempts = 0;
        int maxAttempts = candidates.size();

        for (GridPosition pos : candidates) {
            if (wallsPlaced >= wallCount || attempts >= maxAttempts) break;
            attempts++;

            if (!isValidWallPosition(pos.x(), pos.y(), wallsPlaced > 0)) continue;

            Entity tileEntity = gridSystem.getTileEntity(pos.x(), pos.y());
            if (tileEntity != null) {
                TileComponent tc = tileEntity.getComponent(TileComponent.class);
                if (tc != null) {
                    tc.markAsWall();
                    wallsPlaced++;

                    if (grid instanceof SimpleGrid simpleGrid) {
                        simpleGrid.setTile(pos.x(), pos.y(), new Tile(false));
                    }

                    if (random.nextFloat() < 0.3f && wallsPlaced < wallCount) {
                        placeAdjacentWall(pos.x(), pos.y());
                        wallsPlaced++;
                    }
                }
            }
        }
    }

    /**
     * Generate hazards in random positions.
     * Hazards deal damage but don't block movement (unless specified).
     */
    private void generateHazards(int hazardCount, int waveNumber) {
        if (grid == null || hazardSystem == null || hazardCount <= 0) return;
        List<GridPosition> candidates = getCandidatePositions();

        shuffleList(candidates);

        int hazardsPlaced = 0;
        int attempts = 0;
        int maxAttempts = candidates.size();

        for (GridPosition pos : candidates) {
            if (hazardsPlaced >= hazardCount || attempts >= maxAttempts) break;
            attempts++;

            if (!isValidHazardPosition(pos.x(), pos.y())) continue;

            HazardComponent.HazardType type = selectHazardType(waveNumber);
            int damage = calculateHazardDamage(type, waveNumber);
            int duration = -1; // Permanent hazards for wave layouts

            // Place hazard
            hazardSystem.createHazard(pos.x(), pos.y(), type, damage, duration);
            hazardsPlaced++;
        }
    }

    /**
     * Try to place a wall adjacent to an existing wall.
     */
    private void placeAdjacentWall(int x, int y) {
        if (grid == null || gridSystem == null) return;

        int[][] offsets = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        shuffleArray(offsets);

        for (int[] offset : offsets) {
            int nx = x + offset[0];
            int ny = y + offset[1];

            if (isValidWallPosition(nx, ny, true)) {
                Entity tileEntity = gridSystem.getTileEntity(nx, ny);
                if (tileEntity != null) {
                    TileComponent tc = tileEntity.getComponent(TileComponent.class);
                    if (tc != null && tc.walkable) {
                        tc.markAsWall();

                        if (grid instanceof SimpleGrid simpleGrid) {
                            simpleGrid.setTile(nx, ny, new Tile(false));
                        }
                        return;
                    }
                }
            }
        }
    }

    /**
     * Check if a position is valid for wall placement.
     */
    private boolean isValidWallPosition(int x, int y, boolean allowClustering) {
        if (grid == null || gridSystem == null) return false;

        int width = grid.getWidth();
        int height = grid.getHeight();

        if (x < 0 || y < 0 || x >= width || y >= height) return false;

        if (y < SPAWN_ZONE_BOTTOM || y >= height - SPAWN_ZONE_TOP) return false;

        Entity occupant = gridSystem.getOccupantEntity(x, y);
        if (occupant != null) {
            return false;
        }

        Entity tileEntity = gridSystem.getTileEntity(x, y);
        if (tileEntity != null) {
            TileComponent tc = tileEntity.getComponent(TileComponent.class);
            if (tc != null && !tc.walkable) return false;
        }

        return allowClustering || countAdjacentWalls(x, y) < 2;
    }

    /**
     * Check if a position is valid for hazard placement.
     * Implements safety rules to ensure hazards are dangerous but fair.
     */
    private boolean isValidHazardPosition(int x, int y) {
        if (grid == null || gridSystem == null) return false;

        int width = grid.getWidth();
        int height = grid.getHeight();

        if (x < 0 || y < 0 || x >= width || y >= height) return false;

        if (y < SPAWN_ZONE_BOTTOM) return false;

        if (y >= height - SPAWN_ZONE_TOP) return false;

        Entity occupant = gridSystem.getOccupantEntity(x, y);
        if (occupant != null) {
            return false;
        }

        if (isAdjacentToPlayerSpawn(y)) {
            return false;
        }

        Entity tileEntity = gridSystem.getTileEntity(x, y);
        if (tileEntity != null) {
            TileComponent tc = tileEntity.getComponent(TileComponent.class);
            if (tc != null && !tc.walkable) return false;
        }

        if (hazardSystem.getHazard(x, y) != null) return false;

        return !wouldFullySurroundTile(x, y);
    }

    /**
     * Check if position is adjacent (orthogonally) to player spawn zone.
     * Player spawn is y=0 to y=SPAWN_ZONE_BOTTOM-1.
     */
    private boolean isAdjacentToPlayerSpawn(int y) {
        return y == SPAWN_ZONE_BOTTOM;
    }

    /**
     * Check if placing a hazard at this position would fully surround any walkable tile.
     * A tile is "fully surrounded" if all 4 orthogonal neighbors are hazards/walls.
     */
    private boolean wouldFullySurroundTile(int x, int y) {
        if (grid == null || gridSystem == null) return false;

        int[][] offsets = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

        for (int[] offset : offsets) {
            int nx = x + offset[0];
            int ny = y + offset[1];

            if (!grid.inBounds(nx, ny)) continue;

            if (!isWalkableAt(nx, ny)) continue;

            if (wouldSurroundTile(nx, ny, x, y)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Check if a tile at (tileX, tileY) would be surrounded after placing a hazard at (hazardX, hazardY).
     * A tile is surrounded if all 4 orthogonal neighbors are walls/hazards.
     */
    private boolean wouldSurroundTile(int tileX, int tileY, int hazardX, int hazardY) {
        if (grid == null) return false;

        int[][] offsets = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int blockedNeighbors = 0;

        for (int[] offset : offsets) {
            int nx = tileX + offset[0];
            int ny = tileY + offset[1];

            if (!grid.inBounds(nx, ny)) {
                blockedNeighbors++;
                continue;
            }

            if (nx == hazardX && ny == hazardY) {
                blockedNeighbors++;
                continue;
            }

            if (!isWalkableAt(nx, ny)) {
                blockedNeighbors++;
                continue;
            }

            if (hazardSystem.getHazard(nx, ny) != null) {
                blockedNeighbors++;
            }
        }

        return blockedNeighbors >= 4;
    }

    /**
     * Count how many adjacent tiles are walls.
     */
    private int countAdjacentWalls(int x, int y) {
        if (gridSystem == null) return 0;

        int count = 0;
        int[][] offsets = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

        for (int[] offset : offsets) {
            int nx = x + offset[0];
            int ny = y + offset[1];

            Entity tileEntity = gridSystem.getTileEntity(nx, ny);
            if (tileEntity != null) {
                TileComponent tc = tileEntity.getComponent(TileComponent.class);
                if (tc != null && !tc.walkable) {
                    count++;
                }
            }
        }

        return count;
    }

    /**
     * Get all candidate positions (excluding spawn zones).
     */
    private List<GridPosition> getCandidatePositions() {
        List<GridPosition> positions = new ArrayList<>();
        if (grid == null) return positions;

        int width = grid.getWidth();
        int height = grid.getHeight();

        for (int x = 0; x < width; x++) {
            for (int y = SPAWN_ZONE_BOTTOM; y < height - SPAWN_ZONE_TOP; y++) {
                positions.add(new GridPosition(x, y));
            }
        }

        return positions;
    }

    /**
     * Validate that the layout is connected and navigable.
     * Uses BFS flood-fill to ensure all spawn zones can reach each other.
     *
     * @return true if layout is valid (all regions connected), false otherwise
     */
    private boolean validateConnectivity() {
        if (grid == null || gridSystem == null) return false;

        int width = grid.getWidth();
        int height = grid.getHeight();

        int startX = -1, startY = -1;
        for (int y = 0; y < SPAWN_ZONE_BOTTOM; y++) {
            for (int x = 0; x < width; x++) {
                if (isWalkableAt(x, y)) {
                    startX = x;
                    startY = y;
                    break;
                }
            }
            if (startX >= 0) break;
        }

        if (startX < 0) {
            LOGGER.warning("No walkable tile found in player spawn zone");
            return false;
        }

        boolean[][] visited = new boolean[width][height];
        List<GridPosition> queue = new ArrayList<>();
        queue.add(new GridPosition(startX, startY));
        visited[startX][startY] = true;
        int reachableCount = 1;
        int walkableCount = 0;

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (isWalkableAt(x, y)) {
                    walkableCount++;
                }
            }
        }

        int queueIndex = 0;
        while (queueIndex < queue.size()) {
            GridPosition current = queue.get(queueIndex++);

            List<GridPosition> neighbors = grid.getNeighbors(current.x(), current.y());
            for (GridPosition neighbor : neighbors) {
                int nx = neighbor.x();
                int ny = neighbor.y();

                if (!visited[nx][ny] && isWalkableAt(nx, ny)) {
                    visited[nx][ny] = true;
                    queue.add(neighbor);
                    reachableCount++;
                }
            }
        }

        boolean playerZoneReachable = checkZoneReachable(visited, 0, SPAWN_ZONE_BOTTOM);
        boolean enemyZoneReachable = checkZoneReachable(visited, height - SPAWN_ZONE_TOP, height);

        if (!playerZoneReachable) {
            LOGGER.fine("Player spawn zone not fully reachable");
            return false;
        }

        if (!enemyZoneReachable) {
            LOGGER.fine("Enemy spawn zone not fully reachable");
            return false;
        }

        int reachablePercent = (reachableCount * 100) / Math.max(1, walkableCount);
        return reachablePercent >= MIN_REACHABLE_PERCENT;
    }

    /**
     * Check if at least one tile in a zone is reachable.
     */
    private boolean checkZoneReachable(boolean[][] visited, int yStart, int yEnd) {
        if (grid == null) return false;

        int width = grid.getWidth();
        for (int y = yStart; y < yEnd; y++) {
            for (int x = 0; x < width; x++) {
                if (visited[x][y] && isWalkableAt(x, y)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Check if a tile is walkable (not a wall).
     */
    private boolean isWalkableAt(int x, int y) {
        if (gridSystem == null || grid == null) return false;
        if (!grid.inBounds(x, y)) return false;

        Entity tileEntity = gridSystem.getTileEntity(x, y);
        if (tileEntity == null) return false;

        TileComponent tc = tileEntity.getComponent(TileComponent.class);
        return tc != null && tc.walkable;
    }

    /**
     * Select hazard type based on wave number.
     */
    private HazardComponent.HazardType selectHazardType(int waveNumber) {
        float roll = random.nextFloat();

        if (waveNumber >= 5 && roll < 0.2f) {
            return HazardComponent.HazardType.SPIKE;
        } else if (waveNumber >= 3 && roll < 0.4f) {
            return HazardComponent.HazardType.POISON;
        } else {
            return HazardComponent.HazardType.FIRE;
        }
    }

    /**
     * Calculate hazard damage based on type and wave number.
     */
    private int calculateHazardDamage(HazardComponent.HazardType type, int waveNumber) {
        int baseDamage = switch (type) {
            case FIRE -> 2;
            case POISON -> 1;
            case SPIKE -> 3;
            case EXPLOSION -> 5;
        };

        int scaledDamage = baseDamage + (waveNumber / 3);
        return Math.min(scaledDamage, baseDamage * 2);
    }

    /**
     * Shuffle a list in-place using Fisher-Yates algorithm.
     */
    private void shuffleList(List<GridPosition> list) {
        for (int i = list.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            GridPosition temp = list.get(i);
            list.set(i, list.get(j));
            list.set(j, temp);
        }
    }

    /**
     * Shuffle an array in-place using Fisher-Yates algorithm.
     */
    private void shuffleArray(int[][] array) {
        for (int i = array.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int[] temp = array[i];
            array[i] = array[j];
            array[j] = temp;
        }
    }
}

