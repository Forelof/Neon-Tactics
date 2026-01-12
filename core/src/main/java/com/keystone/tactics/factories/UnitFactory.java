package com.keystone.tactics.factories;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.graphics.Color;
import com.keystone.tactics.components.*;
import com.keystone.tactics.components.RoleComponent.Role;
import com.keystone.tactics.interfaces.Ability;

import java.util.List;
import java.util.ArrayList;

public class UnitFactory {

    /**
     * Private constructor to prevent instantiation of utility class.
     */
    private UnitFactory() {}

    public static Entity createUnit(
        Engine engine,
        int x, int y,
        int hp, int ap,
        FactionComponent.Faction faction,
        List<Ability> abilities,
        Color color,
        Role role
    ) {
        if (engine == null) return null;
        Entity entity = new Entity();

        PositionComponent pos = new PositionComponent(); pos.x = x; pos.y = y;

        StatsComponent stats = new StatsComponent();
        stats.hp = hp; stats.maxHP = hp; stats.maxAP = ap; stats.currentAP = ap;

        AbilityComponent ac = new AbilityComponent();
        ac.abilities = abilities != null ? new ArrayList<>(abilities) : new ArrayList<>();

        FactionComponent fc = new FactionComponent(); fc.faction = faction;
        StatusComponent statusComp = new StatusComponent();
        UnitReferenceComponent ref = new UnitReferenceComponent();
        ColorComponent colorComp = new ColorComponent(color);
        RoleComponent roleComp = new RoleComponent(role);

        entity.add(pos); entity.add(stats); entity.add(ac); entity.add(fc);
        entity.add(statusComp); entity.add(ref); entity.add(colorComp); entity.add(roleComp);
        engine.addEntity(entity);
        return entity;
    }
}
