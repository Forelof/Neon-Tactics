package com.keystone.tactics.utilities;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.StatusComponent;
import com.keystone.tactics.effects.StatusEffectType;
import com.keystone.tactics.models.StatusEffect;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for StatusEffectDamageModifier utility class.
 */
class StatusEffectDamageModifierTest {

    @Test
    void testCalculateAttackModifier_noStatusComponent() {
        Entity entity = new Entity();
        assertEquals(0, StatusEffectDamageModifier.calculateAttackModifier(entity));
    }

    @Test
    void testCalculateAttackModifier_nullEntity() {
        assertEquals(0, StatusEffectDamageModifier.calculateAttackModifier(null));
    }

    @Test
    void testCalculateAttackModifier_withBuffAttack() {
        Entity entity = createEntityWithStatus(
            new StatusEffect(StatusEffectType.BUFF_ATTACK, 3, 2)
        );

        assertEquals(2, StatusEffectDamageModifier.calculateAttackModifier(entity));
    }

    @Test
    void testCalculateAttackModifier_withDebuffAttack() {
        Entity entity = createEntityWithStatus(
            new StatusEffect(StatusEffectType.DEBUFF_ATTACK, 3, 1)
        );

        assertEquals(-1, StatusEffectDamageModifier.calculateAttackModifier(entity));
    }

    @Test
    void testCalculateAttackModifier_withMultipleBuffs() {
        StatusComponent statusComp = new StatusComponent();
        statusComp.statusEffects.add(new StatusEffect(StatusEffectType.BUFF_ATTACK, 3, 2));
        statusComp.statusEffects.add(new StatusEffect(StatusEffectType.BUFF_ATTACK, 2, 1));

        Entity entity = new Entity();
        entity.add(statusComp);

        assertEquals(3, StatusEffectDamageModifier.calculateAttackModifier(entity));
    }

    @Test
    void testCalculateAttackModifier_withBuffAndDebuff() {
        StatusComponent statusComp = new StatusComponent();
        statusComp.statusEffects.add(new StatusEffect(StatusEffectType.BUFF_ATTACK, 3, 3));
        statusComp.statusEffects.add(new StatusEffect(StatusEffectType.DEBUFF_ATTACK, 2, 1));

        Entity entity = new Entity();
        entity.add(statusComp);

        assertEquals(2, StatusEffectDamageModifier.calculateAttackModifier(entity)); // 3 - 1
    }

    @Test
    void testCalculateShieldValue_noShield() {
        Entity entity = new Entity();
        entity.add(new StatusComponent());

        assertEquals(0, StatusEffectDamageModifier.calculateShieldValue(entity));
    }

    @Test
    void testCalculateShieldValue_withShield() {
        Entity entity = createEntityWithStatus(
            new StatusEffect(StatusEffectType.SHIELD, 3, 5)
        );

        assertEquals(5, StatusEffectDamageModifier.calculateShieldValue(entity));
    }

    @Test
    void testCalculateShieldValue_withMultipleShields() {
        StatusComponent statusComp = new StatusComponent();
        statusComp.statusEffects.add(new StatusEffect(StatusEffectType.SHIELD, 3, 3));
        statusComp.statusEffects.add(new StatusEffect(StatusEffectType.SHIELD, 2, 2));

        Entity entity = new Entity();
        entity.add(statusComp);

        assertEquals(5, StatusEffectDamageModifier.calculateShieldValue(entity));
    }

    @Test
    void testCalculateVulnerabilityValue_noVulnerability() {
        Entity entity = new Entity();
        entity.add(new StatusComponent());

        assertEquals(0, StatusEffectDamageModifier.calculateVulnerabilityValue(entity));
    }

    @Test
    void testCalculateVulnerabilityValue_withVulnerability() {
        Entity entity = createEntityWithStatus(
            new StatusEffect(StatusEffectType.VULNERABLE, 3, 2)
        );

        assertEquals(2, StatusEffectDamageModifier.calculateVulnerabilityValue(entity));
    }

    @Test
    void testApplyShieldReduction_noShield() {
        Entity entity = new Entity();
        entity.add(new StatusComponent());

        assertEquals(10, StatusEffectDamageModifier.applyShieldReduction(entity, 10));
    }

    @Test
    void testApplyShieldReduction_partialBlock() {
        Entity entity = createEntityWithStatus(
            new StatusEffect(StatusEffectType.SHIELD, 3, 3)
        );

        assertEquals(7, StatusEffectDamageModifier.applyShieldReduction(entity, 10));
    }

    @Test
    void testApplyShieldReduction_fullBlock() {
        Entity entity = createEntityWithStatus(
            new StatusEffect(StatusEffectType.SHIELD, 3, 15)
        );

        // Should still deal minimum 1 damage
        assertEquals(1, StatusEffectDamageModifier.applyShieldReduction(entity, 10));
    }

    @Test
    void testApplyShieldReduction_exactBlock() {
        Entity entity = createEntityWithStatus(
            new StatusEffect(StatusEffectType.SHIELD, 3, 10)
        );

        // Shield exactly equals damage - should still deal minimum 1 damage
        assertEquals(1, StatusEffectDamageModifier.applyShieldReduction(entity, 10));
    }

    @Test
    void testApplyVulnerabilityAmplification_noVulnerability() {
        Entity entity = new Entity();
        entity.add(new StatusComponent());

        assertEquals(10, StatusEffectDamageModifier.applyVulnerabilityAmplification(entity, 10));
    }

    @Test
    void testApplyVulnerabilityAmplification_withVulnerability() {
        Entity entity = createEntityWithStatus(
            new StatusEffect(StatusEffectType.VULNERABLE, 3, 2)
        );

        assertEquals(12, StatusEffectDamageModifier.applyVulnerabilityAmplification(entity, 10));
    }

    @Test
    void testApplyVulnerabilityAmplification_withMultipleVulnerabilities() {
        StatusComponent statusComp = new StatusComponent();
        statusComp.statusEffects.add(new StatusEffect(StatusEffectType.VULNERABLE, 3, 2));
        statusComp.statusEffects.add(new StatusEffect(StatusEffectType.VULNERABLE, 2, 1));

        Entity entity = new Entity();
        entity.add(statusComp);

        assertEquals(13, StatusEffectDamageModifier.applyVulnerabilityAmplification(entity, 10));
    }

    // Helper methods

    private Entity createEntityWithStatus(StatusEffect... effects) {
        Entity entity = new Entity();
        StatusComponent statusComp = new StatusComponent();

        for (StatusEffect effect : effects) {
            statusComp.statusEffects.add(effect);
        }

        entity.add(statusComp);
        return entity;
    }
}

