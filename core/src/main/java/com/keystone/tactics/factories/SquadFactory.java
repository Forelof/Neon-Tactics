package com.keystone.tactics.factories;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.graphics.Color;
import com.keystone.tactics.abilities.SimpleAbility;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.RoleComponent.Role;
import com.keystone.tactics.effects.*;
import com.keystone.tactics.interfaces.Ability;
import com.keystone.tactics.models.StatusEffect;
import com.keystone.tactics.targeting.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Factory for spawning player squads with distinct colors, roles, and basic abilities.
 * Follows the neon aesthetic theme with vibrant colors for each squad member.
 * Each unit has a lightweight arcade-style role (Striker, Vanguard, Blaster, Runner, Support).
 */
public class SquadFactory {

    private static final Color NEON_CYAN = new Color(0.0f, 0.9f, 0.9f, 1f);
    private static final Color NEON_MAGENTA = new Color(0.9f, 0.0f, 0.9f, 1f);
    private static final Color NEON_YELLOW = new Color(0.9f, 0.9f, 0.0f, 1f);
    private static final Color NEON_GREEN = new Color(0.0f, 1.0f, 0.4f, 1f);
    private static final Color NEON_ORANGE = new Color(1.0f, 0.5f, 0.0f, 1f);

    /**
     * Private constructor to prevent instantiation of utility class.
     */
    private SquadFactory() {}

    /**
     * Spawns a custom player squad based on selected roles from character selection.
     * Units are positioned at the bottom of the 8x8 arena.
     *
     * @param engine The Ashley ECS engine
     * @param selectedRoles List of 3 selected roles (exactly 3 expected)
     * @return List of created player entities
     */
    public static List<Entity> spawnCustomPlayerSquad(Engine engine, List<Role> selectedRoles) {
        if (engine == null || selectedRoles == null || selectedRoles.isEmpty()) {
            return spawnDefaultPlayerSquad(engine);
        }

        List<Entity> squad = new ArrayList<>();

        int[][] positions = {
            {2, 1},
            {4, 1},
            {6, 1}
        };

        for (int i = 0; i < Math.min(selectedRoles.size(), 3); i++) {
            Role role = selectedRoles.get(i);
            int x = positions[i][0];
            int y = positions[i][1];
            Color color = getRoleColor(role);

            Entity unit = createPlayerUnit(engine, x, y, color, role);
            if (unit != null) {
                squad.add(unit);
            }
        }

        return squad;
    }

    /**
     * Get the neon color for a specific role.
     */
    private static Color getRoleColor(Role role) {
        return switch (role) {
            case STRIKER -> NEON_CYAN;
            case VANGUARD -> NEON_MAGENTA;
            case BLASTER -> NEON_YELLOW;
            case RUNNER -> NEON_GREEN;
            case SUPPORT -> NEON_ORANGE;
        };
    }

    /**
     * Spawns a default player squad of 3 units at the bottom of the 8x8 arena.
     * Units have distinct neon colors, roles, and basic attack abilities.
     * Default squad: Striker (Cyan), Vanguard (Magenta), Blaster (Yellow)
     *
     * @param engine The Ashley ECS engine
     * @return List of created player entities
     */
    public static List<Entity> spawnDefaultPlayerSquad(Engine engine) {
        if (engine == null) return new ArrayList<>();

        List<Entity> squad = new ArrayList<>();

        int[][] positions = {
            {1, 1},
            {2, 1},
            {4, 1},
            {6, 1},
            {7, 1}
        };

        Color[] colors = {NEON_GREEN, NEON_CYAN, NEON_MAGENTA, NEON_YELLOW, NEON_ORANGE};
        Role[] roles = {Role.RUNNER, Role.STRIKER, Role.VANGUARD, Role.BLASTER, Role.SUPPORT};

        for (int i = 0; i < 5; i++) {
            int x = positions[i][0];
            int y = positions[i][1];
            Color color = colors[i];
            Role role = roles[i];

            Entity unit = createPlayerUnit(engine, x, y, color, role);
            if (unit != null) {
                squad.add(unit);
            }
        }

        return squad;
    }

    /**
     * Creates a single player unit with basic stats, abilities, and role.
     *
     * @param engine The Ashley ECS engine
     * @param x Grid X position
     * @param y Grid Y position
     * @param color Distinct neon color for this unit
     * @param role Unit's role (determines abilities and playstyle)
     * @return Created entity or null if engine is null
     */
    public static Entity createPlayerUnit(Engine engine, int x, int y, Color color, Role role) {
        if (engine == null) return null;

        int hp = getRoleHP(role);
        int ap = 2;

        List<Ability> abilities = new ArrayList<>(createRoleAbilities(role));

        return UnitFactory.createUnit(
            engine,
            x, y,
            hp, ap,
            FactionComponent.Faction.PLAYER,
            abilities,
            color,
            role
        );
    }

    /**
     * Get HP based on role (Vanguard has more HP as a tank).
     */
    private static int getRoleHP(Role role) {
        return role == Role.VANGUARD ? 12 : 10;
    }

    /**
     * Create role-specific abilities.
     */
    private static List<Ability> createRoleAbilities(Role role) {
        List<Ability> abilities = new ArrayList<>();

        switch (role) {
            case STRIKER:
                abilities.add(new SimpleAbility(
                    "Strike",
                    1,
                    new UnitRangeTargetingRule(1, false, true, false),
                    new DamageEffect(5, true)
                ));
                abilities.add(new SimpleAbility(
                    "Rage",
                    1,
                    new SelfTargetingRule(),
                    new StatusEffectApply(
                        new StatusEffect(
                            StatusEffectType.BUFF_ATTACK,
                            8,
                            2
                        )
                    )
                ));
                abilities.add(new SimpleAbility(
                    "Rend",
                    1,
                    new UnitRangeTargetingRule(1, false, true, false),
                    new CompositeEffect(
                        new DamageEffect(3, true),
                        new StatusEffectApply(
                            new StatusEffect(
                                StatusEffectType.BLEED,
                                6,
                                1,
                                new DamageEffect(2, false),
                                null
                            )
                        )
                    )
                ));
                break;

            case VANGUARD:
                abilities.add(new SimpleAbility(
                    "Bash",
                    1,
                    new UnitRangeTargetingRule(1, false, true, false),
                    new CompositeEffect(
                            new DamageEffect(4, true),
                            new KnockbackEffect(1, true)
                    )
                ));
                abilities.add(new SimpleAbility(
                    "Slam",
                    1,
                    new UnitRangeTargetingRule(1, false, true, false),
                    new CompositeEffect(
                        new DamageEffect(4, true),
                        new StatusEffectApply(
                            new StatusEffect(
                                StatusEffectType.DEBUFF_ATTACK,
                                6,
                                2
                            )
                        )
                    )
                ));
                abilities.add(new SimpleAbility(
                    "Shield Wall",
                    1,
                    new SelfTargetingRule(),
                    new StatusEffectApply(
                        new StatusEffect(
                            StatusEffectType.SHIELD,
                            8,
                            2
                        )
                    )
                ));
                break;

            case BLASTER:
                abilities.add(new SimpleAbility(
                    "Explosive Grenade",
                    1,
                    new TileRangeTargetingRule(4),
                    new AOEEffect(
                        1,
                        new DamageEffect(2, true),
                        AOEEffect.TargetFilter.ENEMIES,
                        true
                    )
                ));
                abilities.add(new SimpleAbility(
                    "Rapid Shot",
                    1,
                    new UnitRangeTargetingRule(4, false, true, false),
                    new CompositeEffect(
                        new DamageEffect(3, true),
                        new StatusEffectApply(
                            new StatusEffect(
                                StatusEffectType.SLOW,
                                6,
                                1
                            )
                        )
                    )
                ));
                abilities.add(new SimpleAbility(
                    "Stun Grenade",
                    1,
                    new TileRangeTargetingRule(4),
                    new AOEEffect(
                        1,
                        new StunEffect(2),
                        AOEEffect.TargetFilter.ENEMIES,
                        true
                    )
                ));
                break;

            case RUNNER:
                abilities.add(new SimpleAbility(
                    "Phase Shift",
                    1,
                    new TileRangeTargetingRule(4),
                    new TeleportEffect(false)
                ));
                abilities.add(new SimpleAbility(
                    "Aimed Shot",
                    1,
                    new UnitRangeTargetingRule(4, false, true, false),
                    new CompositeEffect(
                        new DamageEffect(3, true),
                        new StatusEffectApply(
                            new StatusEffect(
                                StatusEffectType.VULNERABLE,
                                6,
                                2
                            )
                        )
                    )
                ));
                abilities.add(new SimpleAbility(
                    "Trap",
                    1,
                    new UnitRangeTargetingRule(2, false, true, false),
                    new CompositeEffect(
                        new DamageEffect(2, true),
                        new StunEffect(4)
                    )
                ));
                break;

            case SUPPORT:
                abilities.add(new SimpleAbility(
                    "Focus",
                    1,
                    new AllyTargetingRule(2),
                    new EnhancedGiveAPEffect(1, true, true)
                ));
                abilities.add(new SimpleAbility(
                    "Amplify",
                    1,
                    new SelfTargetingRule(),
                    new AOEEffect(
                        2,
                        new StatusEffectApply(
                            new StatusEffect(
                                StatusEffectType.BUFF_ATTACK,
                                6,
                                1
                            )
                        ),
                        AOEEffect.TargetFilter.ALLIES,
                        true
                    )
                ));
                abilities.add(new SimpleAbility(
                    "Barrier",
                    1,
                    new SelfTargetingRule(),
                    new AOEEffect(
                        2,
                        new StatusEffectApply(
                            new StatusEffect(
                                StatusEffectType.SHIELD,
                                6,
                                1
                            )
                        ),
                        AOEEffect.TargetFilter.ALLIES,
                        true
                    )
                ));
                break;

            default:
                abilities.add(createBasicAttack());
        }

        return abilities;
    }

    /**
     * Creates a basic attack ability that deals 3 damage to a single enemy.
     * Costs 1 AP and ends the turn on use.
     *
     * @return Basic attack ability
     */
    private static Ability createBasicAttack() {
        return new SimpleAbility(
            "Attack",
            1,  // costs 1 AP
            new SingleEnemyTargetingRule(),
            new DamageEffect(3, true)
        );
    }

}

