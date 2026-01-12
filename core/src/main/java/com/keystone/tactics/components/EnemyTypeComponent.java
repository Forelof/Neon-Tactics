package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;
import com.keystone.tactics.enemies.EnemyType;

/**
 * Component that identifies an enemy's type.
 * Used for AI behavior, death effects, and display.
 */
public class EnemyTypeComponent implements Component {
    public EnemyType enemyType;

    public EnemyTypeComponent(EnemyType enemyType) {
        this.enemyType = enemyType;
    }
}

