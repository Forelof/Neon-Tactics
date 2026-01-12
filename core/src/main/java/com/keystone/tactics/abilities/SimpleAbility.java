package com.keystone.tactics.abilities;

import com.keystone.tactics.effects.CompositeEffect;
import com.keystone.tactics.effects.DamageEffect;
import com.keystone.tactics.interfaces.Ability;
import com.keystone.tactics.interfaces.Effect;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.interfaces.TargetingRule;
import com.keystone.tactics.models.GameState;
import com.badlogic.ashley.core.Entity;
import java.util.List;

public class SimpleAbility implements Ability {
    private final String name;
    private final int costAP;
    private final TargetingRule targeting;
    private final Effect effect;

    public SimpleAbility(String name, int costAP,
                         TargetingRule targeting, Effect effect) {
        this.name = name;
        this.costAP = costAP;
        this.targeting = targeting;
        this.effect = effect;
    }

    @Override public String name() { return name; }
    @Override public int costAP() { return costAP; }

    @Override
    public boolean canUse(Entity userEntity, GameState state) {
        com.keystone.tactics.components.StatsComponent sc = userEntity != null ? userEntity.getComponent(com.keystone.tactics.components.StatsComponent.class) : null;
        int ap = sc != null ? sc.currentAP : 0;
        boolean attacked = sc != null && sc.hasAttacked;
        return ap >= costAP && !attacked;
    }

    @Override
    public List<Target> getValidTargets(Entity userEntity, GameState state) {
        return targeting.findTargets(userEntity, state);
    }

    @Override
    public void execute(Entity userEntity, Target target, GameState state) {
        effect.apply(userEntity, target, state);
    }

    @Override
    public boolean endsTurnOnUse() {
        if (effect instanceof DamageEffect) return true;
        return effect instanceof CompositeEffect composite && composite.containsDamage();
    }
}
