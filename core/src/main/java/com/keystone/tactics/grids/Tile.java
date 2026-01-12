package com.keystone.tactics.grids;

/**
 * Represents a tile on the game grid.
 * Stores basic walkability information.
 * Note: For ECS-based tile metadata, see TileComponent.
 * This class is primarily used by the Grid interface.
 */
public record Tile(boolean walkable) {
}
