package com.keystone.tactics.models;

import com.keystone.tactics.effects.StatusEffectType;
import com.keystone.tactics.interfaces.Effect;

public class StatusEffect {
    private StatusEffectType type;
    private int duration;
    private int magnitude;
    private Effect onTickEffect;
    private Effect onExpireEffect;
    private Effect onEndOfTurnEffect;

    public StatusEffect() {
    }

    public StatusEffect(StatusEffectType type, int duration, int magnitude) {
        this.type = type;
        this.duration = duration;
        this.magnitude = magnitude;
    }

    public StatusEffect(StatusEffectType type, int duration, int magnitude, Effect onTickEffect, Effect onExpireEffect) {
        this.type = type;
        this.duration = duration;
        this.magnitude = magnitude;
        this.onTickEffect = onTickEffect;
        this.onExpireEffect = onExpireEffect;
    }

    public StatusEffect(StatusEffectType type, int duration, int magnitude, Effect onTickEffect, Effect onExpireEffect, Effect onEndOfTurnEffect) {
        this.type = type;
        this.duration = duration;
        this.magnitude = magnitude;
        this.onTickEffect = onTickEffect;
        this.onExpireEffect = onExpireEffect;
        this.onEndOfTurnEffect = onEndOfTurnEffect;
    }

    public StatusEffectType getType() {
        return type;
    }

    public void setType(StatusEffectType type) {
        this.type = type;
    }

    public int getDuration() {
        return duration;
    }

    public void setDuration(int duration) {
        this.duration = duration;
    }

    public int getMagnitude() {
        return magnitude;
    }

    public Effect getOnTickEffect() {
        return onTickEffect;
    }

    public Effect getOnExpireEffect() {
        return onExpireEffect;
    }

    public Effect getOnEndOfTurnEffect() {
        if (onEndOfTurnEffect != null) return onEndOfTurnEffect;
        if (type == null) return null;
        return type.getOnEndOfTurnEffect();
    }

    /**
     * Decrement the duration by 1 (to a minimum of 0). Call at end of turn.
     */
    public void tick() {
        if (duration > 0) duration = duration - 1;
    }

    /**
     * Return true if the effect is expired (duration <= 0).
     */
    public boolean isExpired() {
        return duration <= 0;
    }

}
