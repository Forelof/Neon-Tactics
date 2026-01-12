package com.keystone.tactics.utilities;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.UpgradeComponent;
import com.keystone.tactics.models.GameState;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Utility class for calculating damage modifiers from upgrades.
 * Centralizes upgrade-based damage calculations used in DamageEffect.
 */
public class UpgradeDamageModifier {
    private static final Logger LOGGER = Logger.getLogger(UpgradeDamageModifier.class.getName());

    private UpgradeDamageModifier() {}

    /**
     * Calculate total damage bonus from all upgrades on an attacker and target.
     * Includes: Sharpened Strikes, Support Uplink, Runner's Mark, Combo Amplifier.
     *
     * @param attacker The attacking entity
     * @param target The target entity
     * @param state Game state (needed for turn tracking and upgrade checks)
     * @return Total damage bonus from all upgrades
     *
     * @example
     * <pre>
     * int upgradeBonus = UpgradeDamageModifier.calculateUpgradeBonus(
     *     attacker, target, gameState
     * );
     * int finalDamage = baseDamage + upgradeBonus;
     * </pre>
     */
    public static int calculateUpgradeBonus(Entity attacker, Entity target, GameState state) {
        int bonus = 0;

        if (attacker != null) {
            UpgradeComponent attackerUpgrades = attacker.getComponent(UpgradeComponent.class);
            if (attackerUpgrades != null) {
                bonus += applySharpenedStrikes(attackerUpgrades);
                bonus += applySupportUplink(attackerUpgrades);
            }
        }

        if (target != null) {
            UpgradeComponent targetUpgrades = target.getComponent(UpgradeComponent.class);
            if (targetUpgrades != null) {
                bonus += applyRunnersMarkBonus(targetUpgrades);
                bonus += applyComboAmplifier(targetUpgrades, state);
            }
        }

        return bonus;
    }

    /**
     * Apply Sharpened Strikes upgrade bonus.
     * Consumes one charge to add +1 damage.
     *
     * @param upgradeComp The attacker's upgrade component
     * @return Damage bonus (1 if charge consumed, 0 otherwise)
     */
    private static int applySharpenedStrikes(UpgradeComponent upgradeComp) {
        if (upgradeComp.sharpenedStrikesCharges > 0) {
            upgradeComp.sharpenedStrikesCharges--;

            if (LOGGER.isLoggable(Level.FINE)) {
                LOGGER.fine(String.format("Sharpened Strikes: +1 damage, %d charges remaining",
                    upgradeComp.sharpenedStrikesCharges));
            }

            return 1;
        }
        return 0;
    }

    /**
     * Apply Support Uplink upgrade bonus.
     * Consumes the bonus flag to add +1 damage.
     *
     * @param upgradeComp The attacker's upgrade component
     * @return Damage bonus (1 if bonus consumed, 0 otherwise)
     */
    private static int applySupportUplink(UpgradeComponent upgradeComp) {
        if (upgradeComp.hasSupportUplinkDamageBonus) {
            upgradeComp.hasSupportUplinkDamageBonus = false;

            if (LOGGER.isLoggable(Level.FINE)) {
                LOGGER.fine("Support Uplink: +1 damage");
            }

            return 1;
        }
        return 0;
    }

    /**
     * Apply Runner's Mark upgrade bonus.
     * Consumes the debuff on target to add +1 damage.
     *
     * @param targetUpgrade The target's upgrade component
     * @return Damage bonus (1 if mark consumed, 0 otherwise)
     */
    private static int applyRunnersMarkBonus(UpgradeComponent targetUpgrade) {
        if (targetUpgrade.hasRunnersMarkDebuff) {
            targetUpgrade.hasRunnersMarkDebuff = false;

            if (LOGGER.isLoggable(Level.FINE)) {
                LOGGER.fine("Runner's Mark: +1 damage");
            }

            return 1;
        }
        return 0;
    }

    /**
     * Apply Combo Amplifier upgrade bonus.
     * Adds +2 damage if target has been hit 2+ times this turn.
     *
     * @param targetUpgrade The target's upgrade component
     * @param state Game state (for turn number and upgrade check)
     * @return Damage bonus (2 if combo active, 0 otherwise)
     */
    private static int applyComboAmplifier(UpgradeComponent targetUpgrade, GameState state) {
        if (state == null || !state.isUpgradeActive("combo_amplifier")) {
            return 0;
        }

        int currentTurn = state.getTurnNumber();

        if (targetUpgrade.lastHitTurn != currentTurn) {
            targetUpgrade.timesHitThisTurn = 1;
            targetUpgrade.lastHitTurn = currentTurn;
        } else {
            targetUpgrade.timesHitThisTurn++;

            if (targetUpgrade.timesHitThisTurn >= 2) {
                if (LOGGER.isLoggable(Level.FINE)) {
                    LOGGER.fine(String.format("Combo Amplifier: +2 damage (hit %d times this turn)",
                        targetUpgrade.timesHitThisTurn));
                }

                return 2;
            }
        }

        return 0;
    }
}

