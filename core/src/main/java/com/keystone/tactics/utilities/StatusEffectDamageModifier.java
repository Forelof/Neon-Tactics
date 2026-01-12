package com.keystone.tactics.utilities;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.StatusComponent;
import com.keystone.tactics.effects.StatusEffectType;
import com.keystone.tactics.models.StatusEffect;

/**
 * Utility class for calculating damage modifiers from status effects.
 * Centralizes status effect damage calculations used in DamageEffect.
 */
public class StatusEffectDamageModifier {

    private StatusEffectDamageModifier() {}

    /**
     * Calculate total damage modifier from attack buffs/debuffs on an entity.
     * Sums up BUFF_ATTACK (positive) and DEBUFF_ATTACK (negative) effects.
     *
     * @param entity The entity to check for attack modifiers
     * @return Total attack modifier (can be positive, negative, or zero)
     *
     * @example
     * <pre>
     * int modifier = StatusEffectDamageModifier.calculateAttackModifier(attacker);
     * int finalDamage = baseDamage + modifier;
     * </pre>
     */
    public static int calculateAttackModifier(Entity entity) {
        if (entity == null) return 0;

        StatusComponent statusComp = entity.getComponent(StatusComponent.class);
        if (statusComp == null) return 0;

        int modifier = 0;
        for (StatusEffect status : statusComp.statusEffects) {
            if (status.getType() == StatusEffectType.BUFF_ATTACK) {
                modifier += status.getMagnitude();
            } else if (status.getType() == StatusEffectType.DEBUFF_ATTACK) {
                modifier -= status.getMagnitude();
            }
        }

        return modifier;
    }

    /**
     * Calculate total shield value on an entity.
     * Sums up all SHIELD status effects.
     *
     * @param entity The entity to check for shields
     * @return Total shield value (0 if no shields)
     */
    public static int calculateShieldValue(Entity entity) {
        if (entity == null) return 0;

        StatusComponent statusComp = entity.getComponent(StatusComponent.class);
        if (statusComp == null) return 0;

        int totalShield = 0;
        for (StatusEffect status : statusComp.statusEffects) {
            if (status.getType() == StatusEffectType.SHIELD) {
                totalShield += status.getMagnitude();
            }
        }

        return totalShield;
    }

    /**
     * Calculate total vulnerability value on an entity.
     * Sums up all VULNERABLE status effects.
     *
     * @param entity The entity to check for vulnerability
     * @return Total vulnerability value (0 if not vulnerable)
     */
    public static int calculateVulnerabilityValue(Entity entity) {
        if (entity == null) return 0;

        StatusComponent statusComp = entity.getComponent(StatusComponent.class);
        if (statusComp == null) return 0;

        int totalVulnerability = 0;
        for (StatusEffect status : statusComp.statusEffects) {
            if (status.getType() == StatusEffectType.VULNERABLE) {
                totalVulnerability += status.getMagnitude();
            }
        }

        return totalVulnerability;
    }

    /**
     * Apply shield reduction to incoming damage.
     * Reduces damage by shield value, ensuring minimum of 1 damage.
     *
     * @param targetEntity Entity receiving damage
     * @param incomingDamage Damage before shield reduction
     * @return Damage after shield reduction (minimum 1)
     */
    public static int applyShieldReduction(Entity targetEntity, int incomingDamage) {
        int shieldValue = calculateShieldValue(targetEntity);

        if (shieldValue > 0) {
            int reducedDamage = incomingDamage - shieldValue;
            return Math.max(1, reducedDamage);
        }

        return incomingDamage;
    }

    /**
     * Apply vulnerability amplification to incoming damage.
     * Increases damage by vulnerability value.
     *
     * @param targetEntity Entity receiving damage
     * @param incomingDamage Damage before amplification
     * @return Damage after vulnerability amplification
     */
    public static int applyVulnerabilityAmplification(Entity targetEntity, int incomingDamage) {
        int vulnerabilityValue = calculateVulnerabilityValue(targetEntity);

        if (vulnerabilityValue > 0) {
            return incomingDamage + vulnerabilityValue;
        }

        return incomingDamage;
    }
}

