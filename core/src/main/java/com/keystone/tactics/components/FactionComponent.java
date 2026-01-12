package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;

public class FactionComponent implements Component {
    public enum Faction { PLAYER, ENEMY }
    public Faction faction;
}
