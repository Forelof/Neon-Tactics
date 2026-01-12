package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;
import com.keystone.tactics.models.StatusEffect;

import java.util.ArrayList;
import java.util.List;

/**
 * ECS component that mirrors a Unit's status effects for systems that read ECS state.
 * GameState.applyStatusToTarget keeps this component synchronized when present.
 */
public class StatusComponent implements Component {
    public List<StatusEffect> statusEffects = new ArrayList<>();
}

