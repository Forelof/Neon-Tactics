package com.keystone.tactics.effects;

import com.keystone.tactics.interfaces.Effect;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.models.GameState;
import com.badlogic.ashley.core.Entity;

public class CompositeEffect implements Effect {
    private final Effect[] effects;

    public CompositeEffect(Effect... effects) {
        this.effects = effects;
    }

    @Override
    public void apply(Entity userEntity, Target target, GameState state) {
        for (Effect e : effects) e.apply(userEntity, target, state);
    }

    public boolean containsDamage() {
        for (Effect e : effects) {
            if (e instanceof DamageEffect) return true;
            if (e instanceof CompositeEffect composite && composite.containsDamage()) return true;
        }
        return false;
    }
}
