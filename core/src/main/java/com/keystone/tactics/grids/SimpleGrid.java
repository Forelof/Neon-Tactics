package com.keystone.tactics.grids;

import com.keystone.tactics.interfaces.Grid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Small in-memory grid implementation; suitable for tests and core logic that must not depend on libGDX.
 */
public class SimpleGrid implements Grid {
    private final int width;
    private final int height;
    private final Tile[][] tiles;

    private final Map<String, com.badlogic.ashley.core.Entity> occupancy = new HashMap<>();

    public SimpleGrid(int width, int height, Tile defaultTile) {
        this.width = width;
        this.height = height;
        this.tiles = new Tile[width][height];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                this.tiles[x][y] = defaultTile;
            }
        }
    }

    public void setTile(int x, int y, Tile tile) {
        if (!inBounds(x, y)) return;
        tiles[x][y] = tile;
    }

    @Override
    public int getWidth() { return width; }

    @Override
    public int getHeight() { return height; }

    @Override
    public Optional<Tile> getTile(int x, int y) {
        if (!inBounds(x, y)) return Optional.empty();
        return Optional.ofNullable(tiles[x][y]);
    }

    @Override
    public List<GridPosition> getNeighbors(int x, int y) {
        List<GridPosition> out = new ArrayList<>();
        if (!inBounds(x, y)) return out;
        if (inBounds(x + 1, y)) out.add(new GridPosition(x + 1, y));
        if (inBounds(x - 1, y)) out.add(new GridPosition(x - 1, y));
        if (inBounds(x, y + 1)) out.add(new GridPosition(x, y + 1));
        if (inBounds(x, y - 1)) out.add(new GridPosition(x, y - 1));
        return out;
    }

    private String key(int x, int y) { return x + "," + y; }

    /**
     * Initialize unit lists so this grid can answer occupancy queries quickly.
     */
    @Override
    @SuppressWarnings("squid:S3776")
    public void initializeUnits(List<com.badlogic.ashley.core.Entity> playerEntities, List<com.badlogic.ashley.core.Entity> enemyEntities) { // NOSONAR
        occupancy.clear();
        rebuildOccupancy(playerEntities, enemyEntities);
    }

    @SafeVarargs
    private void rebuildOccupancy(List<com.badlogic.ashley.core.Entity>... lists) {
        if (lists == null) return;
        for (List<com.badlogic.ashley.core.Entity> entities : lists) {
            if (entities == null) continue;
            for (com.badlogic.ashley.core.Entity e : entities) {
                if (e == null) continue;
                com.keystone.tactics.components.PositionComponent pc = e.getComponent(com.keystone.tactics.components.PositionComponent.class);
                if (pc != null) {
                    occupancy.put(key(pc.x, pc.y), e);
                }
            }
        }
    }

     @Override
     public java.util.Optional<com.badlogic.ashley.core.Entity> getEntityAt(int x, int y) {
         if (!inBounds(x, y)) return java.util.Optional.empty();
         com.badlogic.ashley.core.Entity e = occupancy.get(key(x, y));
         return java.util.Optional.ofNullable(e);
     }

     @Override
     public void onUnitMoved(com.badlogic.ashley.core.Entity unitEntity, int oldX, int oldY, int newX, int newY) {
         if (unitEntity == null) return;
         occupancy.remove(key(oldX, oldY));
         occupancy.put(key(newX, newY), unitEntity);
     }
 }
