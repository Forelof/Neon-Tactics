package com.keystone.tactics.systems;

import com.badlogic.ashley.core.*;
import com.keystone.tactics.components.TileComponent;
import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.components.OccupancyComponent;
import com.keystone.tactics.interfaces.Grid;
import com.keystone.tactics.grids.Tile;

public class GridSystem extends EntitySystem {
    private final Grid grid;
    private Entity[][] tileEntities;

    public GridSystem(Grid grid) {
        this.grid = grid;
    }

    @Override
    public void addedToEngine(Engine engine) {
        if (grid == null) return;
        int w = grid.getWidth();
        int h = grid.getHeight();
        tileEntities = new Entity[w][h];

        final int SPAWN_BUFFER_Y = 2;
        final int ENEMY_SPAWN_HEIGHT = 2;

        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                Entity e = new Entity();
                PositionComponent pc = new PositionComponent();
                pc.x = x; pc.y = y;
                Tile t = grid.getTile(x, y).orElse(null);
                TileComponent tc;
                if (t == null) {
                    tc = new TileComponent();
                } else {
                    tc = new TileComponent(t.walkable(), 1.0, null);
                }

                if (y < SPAWN_BUFFER_Y) {
                    tc.markAsPlayerSpawn();
                } else if (y >= h - ENEMY_SPAWN_HEIGHT) {
                    tc.markAsEnemySpawn();
                } else if (y == SPAWN_BUFFER_Y) {
                    tc.markAsSpawnBuffer();
                }

                OccupancyComponent oc = new OccupancyComponent();

                e.add(pc);
                e.add(tc);
                e.add(oc);
                engine.addEntity(e);
                tileEntities[x][y] = e;
            }
        }
    }

    @Override
    public void removedFromEngine(Engine engine) {
        if (tileEntities == null) return;
        for (int x = 0; x < tileEntities.length; x++) {
            for (int y = 0; y < tileEntities[x].length; y++) {
                Entity e = tileEntities[x][y];
                if (e != null && engine != null) engine.removeEntity(e);
                tileEntities[x][y] = null;
            }
        }
        tileEntities = null;
    }

    public Entity getTileEntity(int x, int y) {
        if (tileEntities == null) return null;
        if (x < 0 || y < 0 || x >= tileEntities.length || y >= tileEntities[0].length) return null;
        return tileEntities[x][y];
    }

    public void setOccupant(int x, int y, Entity occupant) {
        Entity tile = getTileEntity(x, y);
        if (tile == null) return;
        OccupancyComponent oc = tile.getComponent(OccupancyComponent.class);
        if (oc == null) return;
        oc.occupant = occupant;
    }

    public Entity getOccupantEntity(int x, int y) {
        Entity tile = getTileEntity(x, y);
        if (tile == null) return null;
        OccupancyComponent oc = tile.getComponent(OccupancyComponent.class);
        return oc != null ? oc.occupant : null;
    }
}
