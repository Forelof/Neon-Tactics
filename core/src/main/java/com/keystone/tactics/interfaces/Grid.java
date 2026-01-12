package com.keystone.tactics.interfaces;

import com.keystone.tactics.grids.GridPosition;
import com.keystone.tactics.grids.Tile;
import com.badlogic.ashley.core.Entity;

import java.util.List;
import java.util.Optional;

/**
 * Engine-agnostic grid abstraction.
 * Implementations provide coordinate-based access to tiles and basic helpers.
 * This interface intentionally does not depend on libGDX/Tiled classes.
 */
public interface Grid {
    int getWidth();
    int getHeight();

    default boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < getWidth() && y < getHeight();
    }

    Optional<Tile> getTile(int x, int y);

    /**
     * Return orthogonal neighbors (up/down/left/right) that are within bounds.
     */
    List<GridPosition> getNeighbors(int x, int y);

    /**
     * Entity-based occupancy API: return the Ashley Entity occupying the given tile if any.
     * Implementations should override this to provide efficient lookups. The grid API is entity-first;
     * callers that also maintain legacy domain Units should resolve the domain Unit from an Entity's
     * UnitReferenceComponent when necessary.
     */
    default Optional<Entity> getEntityAt(int x, int y) { return Optional.empty(); }

    default boolean isOccupied(int x, int y) {
        return getEntityAt(x, y).isPresent();
    }

    /**
     * Optionally initialize the grid with references to unit entities so it can compute occupancy efficiently.
     * Implementations that do not need this can leave it as a no-op.
     */
    default void initializeUnits(List<Entity> playerEntities, List<Entity> enemyEntities) { }

    /**
     * Notifies the grid that a unit entity moved; implementations may update cached occupancy maps.
     * Default implementation is a no-op.
     */
    default void onUnitMoved(Entity unitEntity, int oldX, int oldY, int newX, int newY) { }

    /**
     * Optional engine-specific accessor: return a libGDX TileLayer Cell when this Grid is
     * backed by a Tiled map layer. The core `Grid` interface does not depend on libGDX,
     * so the return type is Object. Platform-specific Grid implementations (in `lwjgl3`)
     * may override this to return a `com.badlogic.gdx.maps.tiled.TiledMapTileLayer.Cell`.
     *
     * Default implementation returns null for pure coordinate-based grids.
     */
    default Object getCell(int x, int y) {
        return null;
    }
}
