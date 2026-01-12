package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;

/**
 * Component that tracks score and combo state for scoring system.
 * Attached to a global entity or per-player entity.
 */
public class ScoreComponent implements Component {
    public int totalScore = 0;
    public int currentCombo = 0;
    public float comboTimer = 0f;
    public int maxCombo = 0;

    public int totalKills = 0;
    public int knockbackKills = 0;
    public int explosionKills = 0;
    public int perfectWaves = 0;

    public int chainReactionBonuses = 0;
}

