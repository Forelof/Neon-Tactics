package com.keystone.tactics.utilities;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.UpgradeComponent;
import com.keystone.tactics.models.GameState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for UpgradeDamageModifier utility class.
 */
class UpgradeDamageModifierTest {

    private GameState gameState;

    @BeforeEach
    void setUp() {
        gameState = new GameState();
    }

    @Test
    void testCalculateUpgradeBonus_noUpgrades() {
        Entity attacker = new Entity();
        Entity target = new Entity();

        assertEquals(0, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
    }

    @Test
    void testCalculateUpgradeBonus_nullEntities() {
        assertEquals(0, UpgradeDamageModifier.calculateUpgradeBonus(null, null, gameState));
    }

    @Test
    void testCalculateUpgradeBonus_sharpenedStrikes() {
        Entity attacker = new Entity();
        UpgradeComponent upgradeComp = new UpgradeComponent();
        upgradeComp.sharpenedStrikesCharges = 3;
        attacker.add(upgradeComp);

        Entity target = new Entity();

        // First hit should consume charge and add +1 damage
        assertEquals(1, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
        assertEquals(2, upgradeComp.sharpenedStrikesCharges);

        // Second hit
        assertEquals(1, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
        assertEquals(1, upgradeComp.sharpenedStrikesCharges);

        // Third hit
        assertEquals(1, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
        assertEquals(0, upgradeComp.sharpenedStrikesCharges);

        // No more charges
        assertEquals(0, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
    }

    @Test
    void testCalculateUpgradeBonus_supportUplink() {
        Entity attacker = new Entity();
        UpgradeComponent upgradeComp = new UpgradeComponent();
        upgradeComp.hasSupportUplinkDamageBonus = true;
        attacker.add(upgradeComp);

        Entity target = new Entity();

        // First hit should consume bonus
        assertEquals(1, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
        assertFalse(upgradeComp.hasSupportUplinkDamageBonus);

        // No more bonus
        assertEquals(0, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
    }

    @Test
    void testCalculateUpgradeBonus_runnersMarkage() {
        Entity attacker = new Entity();

        Entity target = new Entity();
        UpgradeComponent targetUpgrade = new UpgradeComponent();
        targetUpgrade.hasRunnersMarkDebuff = true;
        target.add(targetUpgrade);

        // First hit should consume mark
        assertEquals(1, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
        assertFalse(targetUpgrade.hasRunnersMarkDebuff);

        // No more mark
        assertEquals(0, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
    }

    @Test
    void testCalculateUpgradeBonus_comboAmplifier_notActive() {
        Entity attacker = new Entity();

        Entity target = new Entity();
        UpgradeComponent targetUpgrade = new UpgradeComponent();
        target.add(targetUpgrade);

        // Combo amplifier not active - no bonus (even on second hit)
        targetUpgrade.timesHitThisTurn = 1;
        targetUpgrade.lastHitTurn = gameState.getTurnNumber();
        assertEquals(0, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
    }

    @Test
    void testCalculateUpgradeBonus_comboAmplifier_firstHit() {
        gameState.setUpgradeActive("combo_amplifier", true);

        Entity attacker = new Entity();

        Entity target = new Entity();
        UpgradeComponent targetUpgrade = new UpgradeComponent();
        target.add(targetUpgrade);

        // First hit - no bonus yet
        assertEquals(0, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
        assertEquals(1, targetUpgrade.timesHitThisTurn);
    }

    @Test
    void testCalculateUpgradeBonus_comboAmplifier_secondHit() {
        gameState.setUpgradeActive("combo_amplifier", true);

        Entity attacker = new Entity();

        Entity target = new Entity();
        UpgradeComponent targetUpgrade = new UpgradeComponent();
        targetUpgrade.lastHitTurn = gameState.getTurnNumber();
        targetUpgrade.timesHitThisTurn = 1;
        target.add(targetUpgrade);

        // Second hit - +2 damage bonus
        assertEquals(2, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
        assertEquals(2, targetUpgrade.timesHitThisTurn);
    }

    @Test
    void testCalculateUpgradeBonus_comboAmplifier_thirdHit() {
        gameState.setUpgradeActive("combo_amplifier", true);

        Entity attacker = new Entity();

        Entity target = new Entity();
        UpgradeComponent targetUpgrade = new UpgradeComponent();
        targetUpgrade.lastHitTurn = gameState.getTurnNumber();
        targetUpgrade.timesHitThisTurn = 2;
        target.add(targetUpgrade);

        // Third hit - still +2 damage bonus
        assertEquals(2, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
        assertEquals(3, targetUpgrade.timesHitThisTurn);
    }

    @Test
    void testCalculateUpgradeBonus_comboAmplifier_newTurnResetsCounter() {
        gameState.setUpgradeActive("combo_amplifier", true);

        Entity attacker = new Entity();

        Entity target = new Entity();
        UpgradeComponent targetUpgrade = new UpgradeComponent();
        targetUpgrade.lastHitTurn = 0; // Old turn
        targetUpgrade.timesHitThisTurn = 5; // Had lots of hits last turn
        target.add(targetUpgrade);

        // New turn - counter resets
        assertEquals(0, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));
        assertEquals(1, targetUpgrade.timesHitThisTurn);
        assertEquals(gameState.getTurnNumber(), targetUpgrade.lastHitTurn);
    }

    @Test
    void testCalculateUpgradeBonus_multipleUpgrades() {
        gameState.setUpgradeActive("combo_amplifier", true);

        Entity attacker = new Entity();
        UpgradeComponent attackerUpgrade = new UpgradeComponent();
        attackerUpgrade.sharpenedStrikesCharges = 1;
        attackerUpgrade.hasSupportUplinkDamageBonus = true;
        attacker.add(attackerUpgrade);

        Entity target = new Entity();
        UpgradeComponent targetUpgrade = new UpgradeComponent();
        targetUpgrade.hasRunnersMarkDebuff = true;
        targetUpgrade.lastHitTurn = gameState.getTurnNumber();
        targetUpgrade.timesHitThisTurn = 1; // Second hit this turn
        target.add(targetUpgrade);

        // Should get bonuses from all upgrades:
        // +1 Sharpened Strikes
        // +1 Support Uplink
        // +1 Runner's Mark
        // +2 Combo Amplifier (second hit)
        // Total: +5
        assertEquals(5, UpgradeDamageModifier.calculateUpgradeBonus(attacker, target, gameState));

        // Verify charges/flags consumed
        assertEquals(0, attackerUpgrade.sharpenedStrikesCharges);
        assertFalse(attackerUpgrade.hasSupportUplinkDamageBonus);
        assertFalse(targetUpgrade.hasRunnersMarkDebuff);
        assertEquals(2, targetUpgrade.timesHitThisTurn);
    }
}

