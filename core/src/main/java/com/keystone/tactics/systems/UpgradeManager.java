package com.keystone.tactics.systems;

import com.keystone.tactics.models.GameState;
import com.keystone.tactics.upgrades.*;

import java.util.*;
import java.util.logging.Logger;

/**
 * Manages the upgrade system for the roguelike progression.
 * Generates random upgrade choices after each wave and applies selected upgrades.
 */
public class UpgradeManager {
    private static final Logger LOGGER = Logger.getLogger(UpgradeManager.class.getName());

    private final GameState gameState;
    private final Random random;
    private final List<Upgrade> upgradePool;
    private List<Upgrade> currentChoices;

    public UpgradeManager(GameState gameState) {
        this(gameState, new Random());
    }

    public UpgradeManager(GameState gameState, Random random) {
        this.gameState = gameState;
        this.random = random;
        this.upgradePool = new ArrayList<>();
        this.currentChoices = new ArrayList<>();

        initializeUpgradePool();
    }

    /**
     * Initialize the pool of available upgrades.
     */
    private void initializeUpgradePool() {
        upgradePool.add(new SharpenedStrikesUpgrade());
        upgradePool.add(new ReinforcedArmorUpgrade());
        upgradePool.add(new TacticalBootsUpgrade());

        upgradePool.add(new OverloadRoundsUpgrade());
        upgradePool.add(new EmergencyBarrierUpgrade());
        upgradePool.add(new QuickPlanningUpgrade());
        upgradePool.add(new EfficientCastingUpgrade());
        upgradePool.add(new SupportUplinkUpgrade());
        upgradePool.add(new RunnersMarkUpgrade());

        upgradePool.add(new ChainReactionUpgrade());
        upgradePool.add(new ComboAmplifierUpgrade());
    }

    /**
     * Generate 3 random upgrade choices from the pool.
     * Only includes upgrades that can be applied (pass canApply check).
     */
    public void generateUpgradeChoices() {
        List<Upgrade> validUpgrades = new ArrayList<>();

        for (Upgrade upgrade : upgradePool) {
            if (upgrade.canApply(gameState)) {
                validUpgrades.add(upgrade);
            }
        }

        if (validUpgrades.isEmpty()) {
            LOGGER.warning("No valid upgrades available");
            return;
        }

        Collections.shuffle(validUpgrades, random);
        int choiceCount = Math.min(3, validUpgrades.size());
        currentChoices = new ArrayList<>(validUpgrades.subList(0, choiceCount));
    }

    /**
     * Apply a selected upgrade.
     *
     * @param upgradeIndex Index of the upgrade in the current choices (0-2)
     * @return true if upgrade was successfully applied
     */
    public boolean applyUpgrade(int upgradeIndex) {
        if (currentChoices.isEmpty()) {
            LOGGER.warning("No upgrade choices available");
            return false;
        }

        if (upgradeIndex < 0 || upgradeIndex >= currentChoices.size()) {
            return false;
        }

        Upgrade selectedUpgrade = currentChoices.get(upgradeIndex);

        if (!selectedUpgrade.canApply(gameState)) {
            LOGGER.warning("Upgrade cannot be applied: " + selectedUpgrade.getName());
            return false;
        }

        selectedUpgrade.apply(gameState);
        LOGGER.info("Applied upgrade: " + selectedUpgrade.getName());

        currentChoices.clear();

        return true;
    }

    /**
     * Get the current upgrade choices.
     */
    public List<Upgrade> getCurrentChoices() {
        return new ArrayList<>(currentChoices);
    }

}

