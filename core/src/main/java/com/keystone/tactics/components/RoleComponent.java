package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;

/**
 * Component that defines a unit's role (class).
 * Roles are lightweight arcade-style classes that determine abilities and playstyle.
 *
 * Roles:
 * - STRIKER: DPS / Knockback specialist (Dash Punch, Heavy Slam)
 * - VANGUARD: Tank / Control (Shield Bash, Taunt Pulse, Block)
 * - BLASTER: AOE / Explosives (Bomb Toss, Chain Reaction, Firewave)
 * - RUNNER: Mobility / Utility (Phase Shift, Pull/Push, Tile manipulation)
 * - SUPPORT: Buffs / Debuffs (AP battery, Slow, Heal/Shield)
 */
public class RoleComponent implements Component {

    public enum Role {
        STRIKER("Striker", "DPS / Knockback Specialist"),
        VANGUARD("Vanguard", "Tank / Control"),
        BLASTER("Blaster", "AOE / Explosives"),
        RUNNER("Runner", "Mobility / Utility"),
        SUPPORT("Support", "Buffs / Debuffs");

        private final String displayName;
        private final String description;

        Role(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getDescription() {
            return description;
        }
    }

    public Role role;

    public RoleComponent() {
        this.role = Role.STRIKER; // Default
    }

    public RoleComponent(Role role) {
        this.role = role;
    }
}

