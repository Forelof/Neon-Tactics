package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;

public class StatsComponent implements Component {
    public int hp;
    public int maxHP;
    public int maxAP;
    public int currentAP;
    public boolean hasAttacked;
}
