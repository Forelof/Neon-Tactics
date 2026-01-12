package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;

/**
 * Component to track upgrade effects on entities.
 * This stores counters, flags, and state for various upgrades.
 */
public class UpgradeComponent implements Component {

    public int sharpenedStrikesCharges = 0;

    public int tacticalBootsMovementBonus = 0;

    public boolean usedEfficientCastingThisWave = false;

    public int timesHitThisTurn = 0;
    public int lastHitTurn = -1;

    public boolean hasSupportUplinkDamageBonus = false;

    public boolean hasRunnersMarkDebuff = false;

    public boolean emergencyBarrierTriggered = false;
}

