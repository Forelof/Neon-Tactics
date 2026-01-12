package com.keystone.tactics.enemies;

import com.badlogic.gdx.graphics.Color;
import com.keystone.tactics.components.RoleComponent.Role;

/**
 * Defines enemy types with their stats and behaviors.
 * Enemies stay simple - the squad creates the complexity.
 */
public enum EnemyType {
    /**
     * Grunt Swarmers - Fast, weak, spawn in groups.
     * Combo fuel for the player.
     */
    GRUNT(
        "Grunt",
        5,
        2,
        new Color(0.7f, 0.2f, 0.2f, 1f), // Dark red
        Role.STRIKER
    ),

    /**
     * Chargers - Rush straight lines, threaten flanks.
     * Move aggressively toward players.
     */
    CHARGER(
        "Charger",
        7,
        3,
        new Color(0.9f, 0.4f, 0.1f, 1f),
        Role.STRIKER
    ),

    /**
     * Bombers - Explode on death, chain reactions everywhere.
     * Dangerous when grouped together.
     */
    BOMBER(
        "Bomber",
        6,
        2,
        new Color(0.8f, 0.6f, 0.1f, 1f),
        Role.BLASTER
    ),

    /**
     * Bruisers - Slow, high HP, force focus fire.
     * Tanks that absorb damage.
     */
    BRUISER(
        "Bruiser",
        12,
        1,
        new Color(0.5f, 0.1f, 0.1f, 1f),
        Role.VANGUARD
    ),

    /**
     * Elites - Occasional wave bosses with simple patterns.
     * Stronger versions with more HP and damage.
     */
    ELITE(
        "Elite",
        15,
        2,
        new Color(0.9f, 0.1f, 0.5f, 1f),
        Role.VANGUARD
    );

    private final String displayName;
    private final int baseHP;
    private final int baseAP;
    private final Color color;
    private final Role role;

    EnemyType(String displayName, int baseHP, int baseAP, Color color, Role role) {
        this.displayName = displayName;
        this.baseHP = baseHP;
        this.baseAP = baseAP;
        this.color = color;
        this.role = role;
    }

    public String getDisplayName() { return displayName; }
    public int getBaseHP() { return baseHP; }
    public int getBaseAP() { return baseAP; }
    public Color getColor() { return color; }
    public Role getRole() { return role; }
}

