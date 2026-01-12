package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;

/**
 * Component marking a tile as hazardous.
 * Hazards can deal damage, apply status effects, or block movement.
 */
public class HazardComponent implements Component {

    public enum HazardType {
        EXPLOSION,
        FIRE,
        POISON,
        SPIKE
    }

    public HazardType type;
    public int damage;
    public int duration;
    public boolean blocksMovement;

    public HazardComponent(HazardType type, int damage, int duration, boolean blocksMovement) {
        this.type = type;
        this.damage = damage;
        this.duration = duration;
        this.blocksMovement = blocksMovement;
    }
}

