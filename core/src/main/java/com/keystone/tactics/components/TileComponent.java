package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;
import java.util.HashSet;
import java.util.Set;
import java.util.Collections;

/**
 * Component storing tile properties and metadata.
 * Provides convenient query methods for abilities, AI, and pathfinding.
 */
public class TileComponent implements Component {
    public static final String TAG_WALL = "wall";
    public static final String TAG_HAZARD = "hazard";
    public static final String TAG_PLAYER_SPAWN = "player_spawn";
    public static final String TAG_ENEMY_SPAWN = "enemy_spawn";
    public static final String TAG_SPAWN_BUFFER = "spawn_buffer";

    public boolean walkable = true;
    public double movementCost = 1.0;
    public Set<String> tags = Collections.emptySet();

    public TileComponent() {}

    public TileComponent(boolean walkable, double movementCost, Set<String> tags) {
        this.walkable = walkable;
        this.movementCost = movementCost;
        this.tags = tags == null ? Collections.emptySet() : Set.copyOf(tags);
    }

    /**
     * Check if this tile is walkable (not a wall).
     */
    public boolean isWalkable() {
        return walkable;
    }


    /**
     * Mark this tile as a wall.
     */
    public void markAsWall() {
        this.walkable = false;
        this.movementCost = Double.POSITIVE_INFINITY;
        addTag(TAG_WALL);
    }

    /**
     * Mark this tile as having a hazard.
     */
    public void markAsHazard() {
        addTag(TAG_HAZARD);
    }

    /**
     * Remove hazard marking from this tile.
     */
    public void clearHazard() {
        removeTag(TAG_HAZARD);
    }

    /**
     * Mark this tile as part of player spawn zone.
     */
    public void markAsPlayerSpawn() {
        addTag(TAG_PLAYER_SPAWN);
    }

    /**
     * Mark this tile as part of enemy spawn zone.
     */
    public void markAsEnemySpawn() {
        addTag(TAG_ENEMY_SPAWN);
    }

    /**
     * Mark this tile as spawn buffer zone.
     */
    public void markAsSpawnBuffer() {
        addTag(TAG_SPAWN_BUFFER);
    }

    /**
     * Add a custom tag to this tile.
     */
    public void addTag(String tag) {
        if (tag == null || tag.isEmpty()) return;
        if (tags.isEmpty()) {
            tags = new HashSet<>();
        }
        if (tags instanceof HashSet) {
            tags.add(tag);
        } else {
            Set<String> mutableTags = new HashSet<>(tags);
            mutableTags.add(tag);
            tags = mutableTags;
        }
    }

    /**
     * Remove a tag from this tile.
     */
    public void removeTag(String tag) {
        if (tag == null || tags.isEmpty()) return;
        if (tags instanceof HashSet) {
            ((HashSet<String>) tags).remove(tag);
        } else {
            Set<String> mutableTags = new HashSet<>(tags);
            mutableTags.remove(tag);
            tags = mutableTags;
        }
    }

}
