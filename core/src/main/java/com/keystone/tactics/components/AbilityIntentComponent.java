package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;
import com.keystone.tactics.interfaces.Ability;
import com.keystone.tactics.interfaces.Target;

/**
 * Component used to request an ability be used by the entity's unit. Systems will consume this intent.
 */
public class AbilityIntentComponent implements Component {
    public Ability ability;
    public Target target;

    public AbilityIntentComponent(Ability ability, Target target) {
        this.ability = ability;
        this.target = target;
    }
}

