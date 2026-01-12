package com.keystone.tactics.effects;

import com.keystone.tactics.interfaces.Effect;

public enum StatusEffectType {
    STUN,
    ROOT,
    BUFF_ATTACK,
    DEBUFF_ATTACK,
    BUFF_DEFENSE,
    SLOW,
    VULNERABLE,
    SHIELD,
    BLEED,
    CUSTOM;

    private Effect onEndOfTurnEffect;

    public Effect getOnEndOfTurnEffect() {
        return onEndOfTurnEffect;
    }

}
