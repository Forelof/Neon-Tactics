package com.keystone.tactics.factories;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.graphics.Color;
import com.keystone.tactics.components.ColorComponent;
import com.keystone.tactics.components.HealthKitComponent;
import com.keystone.tactics.components.PositionComponent;

/**
 * Factory for creating health kit entities.
 * Centralizes health kit entity creation to ensure consistency and proper lifecycle management.
 */
public class HealthKitFactory {

    private static final Color HEALTH_KIT_COLOR = new Color(0f, 1f, 0.3f, 1f); // Bright green #00FF4D

    private HealthKitFactory() {
    }

    /**
     * Create a health kit entity with custom heal amount.
     *
     * @param engine     The Ashley engine to add the entity to
     * @param x          Grid X position
     * @param y          Grid Y position
     * @param healAmount Amount of HP to restore when picked up
     */
    public static void createHealthKit(Engine engine, int x, int y, int healAmount) {
        if (engine == null) {
            throw new IllegalArgumentException("Engine cannot be null");
        }

        Entity healthKit = new Entity();

        PositionComponent pc = new PositionComponent();
        pc.x = x;
        pc.y = y;
        healthKit.add(pc);

        HealthKitComponent hkc = new HealthKitComponent(healAmount);
        healthKit.add(hkc);

        ColorComponent cc = new ColorComponent(HEALTH_KIT_COLOR);
        healthKit.add(cc);

        engine.addEntity(healthKit);

    }
}

