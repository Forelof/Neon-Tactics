package com.keystone.tactics.upgrades;

/**
 * Upgrade tiers for the roguelike progression system.
 */
public enum UpgradeTier {
    COMMON("Common"),
    UNCOMMON("Uncommon"),
    RARE("Rare"),
    LEGENDARY("Legendary");

    private final String displayName;

    UpgradeTier(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

