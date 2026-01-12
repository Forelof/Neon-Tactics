package com.keystone.tactics.targets;

import com.keystone.tactics.interfaces.Target;
import com.badlogic.ashley.core.Entity;

import java.util.List;

public class UnitTarget implements Target {
    private final Entity entity;

    public UnitTarget(Entity entity) { this.entity = entity; }

    @Override
    public Entity entity() { return entity; }

    @Override
    public List<Entity> entities() { return entity != null ? List.of(entity) : List.of(); }

    @Override
    public Integer getX() { var pc = entity != null ? entity.getComponent(com.keystone.tactics.components.PositionComponent.class) : null; return pc != null ? pc.x : null; }

    @Override
    public Integer getY() { var pc = entity != null ? entity.getComponent(com.keystone.tactics.components.PositionComponent.class) : null; return pc != null ? pc.y : null; }
}
