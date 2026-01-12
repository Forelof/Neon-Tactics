package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;

/**
 * Component marking an entity as a health kit pickup.
 * Health kits spawn when enemies die (20% chance) and heal players who move onto them.
 */
public class HealthKitComponent implements Component {
    /** Amount of HP restored when picked up */
    public int healAmount;

    public HealthKitComponent(int healAmount) {
        this.healAmount = healAmount;
    }
}

