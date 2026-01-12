package com.keystone.tactics.utilities;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.RoleComponent;
import com.keystone.tactics.components.StatsComponent;
import com.keystone.tactics.components.UnitReferenceComponent;
import com.keystone.tactics.models.GameState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for UpgradeApplicator utility class.
 * Tests all stat modification patterns used across upgrade implementations.
 */
class UpgradeApplicatorTest {

    private Engine engine;
    private GameState gameState;

    @BeforeEach
    void setUp() {
        engine = new Engine();
        gameState = new GameState();
        gameState.setEngine(engine);
    }

    @Test
    void testModifyStatsForAllUnits_modifiesAllPlayerUnits() {
        // Create 3 player units
        Entity unit1 = createPlayerUnit(10, 2);
        Entity unit2 = createPlayerUnit(8, 2);
        Entity unit3 = createPlayerUnit(12, 3);

        // Create 1 enemy unit (should not be modified)
        Entity enemy = createEnemyUnit(15, 2);

        engine.addEntity(unit1);
        engine.addEntity(unit2);
        engine.addEntity(unit3);
        engine.addEntity(enemy);

        // Apply HP increase to all player units
        UpgradeApplicator.modifyStatsForAllUnits(gameState, stats -> {
            stats.maxHP += 3;
            stats.hp += 3;
        });

        // Verify player units were modified
        assertEquals(13, unit1.getComponent(StatsComponent.class).maxHP);
        assertEquals(13, unit1.getComponent(StatsComponent.class).hp);
        assertEquals(11, unit2.getComponent(StatsComponent.class).maxHP);
        assertEquals(11, unit2.getComponent(StatsComponent.class).hp);
        assertEquals(15, unit3.getComponent(StatsComponent.class).maxHP);
        assertEquals(15, unit3.getComponent(StatsComponent.class).hp);

        // Verify enemy was not modified
        assertEquals(15, enemy.getComponent(StatsComponent.class).maxHP);
        assertEquals(15, enemy.getComponent(StatsComponent.class).hp);
    }

    @Test
    void testModifyStatsForAllUnits_handlesNoPlayerUnits() {
        // Create only enemy units
        Entity enemy1 = createEnemyUnit(10, 2);
        Entity enemy2 = createEnemyUnit(8, 2);

        engine.addEntity(enemy1);
        engine.addEntity(enemy2);

        // Should not throw exception
        assertDoesNotThrow(() -> {
            UpgradeApplicator.modifyStatsForAllUnits(gameState, stats -> {
                stats.maxHP += 5;
            });
        });

        // Enemies should remain unmodified
        assertEquals(10, enemy1.getComponent(StatsComponent.class).maxHP);
        assertEquals(8, enemy2.getComponent(StatsComponent.class).maxHP);
    }

    @Test
    void testModifyStatsForAllUnits_handlesNullStatsComponent() {
        // Create entity without StatsComponent
        Entity unit = new Entity();
        FactionComponent faction = new FactionComponent();
        faction.faction = FactionComponent.Faction.PLAYER;
        unit.add(faction);
        engine.addEntity(unit);

        // Should not throw exception when StatsComponent is missing
        assertDoesNotThrow(() -> {
            UpgradeApplicator.modifyStatsForAllUnits(gameState, stats -> {
                stats.maxHP += 5;
            });
        });
    }

    @Test
    void testModifyStatsForRole_modifiesOnlyMatchingRole() {
        // Create units with different roles
        Entity support1 = createPlayerUnitWithRole(10, 2, RoleComponent.Role.SUPPORT);
        Entity support2 = createPlayerUnitWithRole(8, 2, RoleComponent.Role.SUPPORT);
        Entity striker = createPlayerUnitWithRole(12, 2, RoleComponent.Role.STRIKER);
        Entity vanguard = createPlayerUnitWithRole(15, 2, RoleComponent.Role.VANGUARD);

        engine.addEntity(support1);
        engine.addEntity(support2);
        engine.addEntity(striker);
        engine.addEntity(vanguard);

        // Apply bonus to SUPPORT units only
        UpgradeApplicator.modifyStatsForRole(gameState, RoleComponent.Role.SUPPORT, stats -> {
            stats.maxHP += 2;
            stats.hp += 2;
            stats.maxAP += 1;
            stats.currentAP += 1;
        });

        // Verify only SUPPORT units were modified
        StatsComponent support1Stats = support1.getComponent(StatsComponent.class);
        assertEquals(12, support1Stats.maxHP);
        assertEquals(12, support1Stats.hp);
        assertEquals(3, support1Stats.maxAP);
        assertEquals(3, support1Stats.currentAP);

        StatsComponent support2Stats = support2.getComponent(StatsComponent.class);
        assertEquals(10, support2Stats.maxHP);
        assertEquals(10, support2Stats.hp);
        assertEquals(3, support2Stats.maxAP);

        // Verify other roles were not modified
        assertEquals(12, striker.getComponent(StatsComponent.class).maxHP);
        assertEquals(2, striker.getComponent(StatsComponent.class).maxAP);
        assertEquals(15, vanguard.getComponent(StatsComponent.class).maxHP);
        assertEquals(2, vanguard.getComponent(StatsComponent.class).maxAP);
    }

    @Test
    void testModifyStatsForRole_handlesNoMatchingRole() {
        // Create units without SUPPORT role
        Entity striker = createPlayerUnitWithRole(10, 2, RoleComponent.Role.STRIKER);
        Entity vanguard = createPlayerUnitWithRole(12, 2, RoleComponent.Role.VANGUARD);

        engine.addEntity(striker);
        engine.addEntity(vanguard);

        // Should not throw exception
        assertDoesNotThrow(() -> {
            UpgradeApplicator.modifyStatsForRole(gameState, RoleComponent.Role.SUPPORT, stats -> {
                stats.maxHP += 5;
            });
        });

        // Units should remain unmodified
        assertEquals(10, striker.getComponent(StatsComponent.class).maxHP);
        assertEquals(12, vanguard.getComponent(StatsComponent.class).maxHP);
    }

    @Test
    void testHasUnitWithRole_returnsTrueWhenRoleExists() {
        Entity support = createPlayerUnitWithRole(10, 2, RoleComponent.Role.SUPPORT);
        Entity striker = createPlayerUnitWithRole(12, 2, RoleComponent.Role.STRIKER);

        engine.addEntity(support);
        engine.addEntity(striker);

        assertTrue(UpgradeApplicator.hasUnitWithRole(gameState, RoleComponent.Role.SUPPORT));
        assertTrue(UpgradeApplicator.hasUnitWithRole(gameState, RoleComponent.Role.STRIKER));
    }

    @Test
    void testHasUnitWithRole_returnsFalseWhenRoleDoesNotExist() {
        Entity striker = createPlayerUnitWithRole(10, 2, RoleComponent.Role.STRIKER);

        engine.addEntity(striker);

        assertFalse(UpgradeApplicator.hasUnitWithRole(gameState, RoleComponent.Role.SUPPORT));
        assertFalse(UpgradeApplicator.hasUnitWithRole(gameState, RoleComponent.Role.VANGUARD));
        assertFalse(UpgradeApplicator.hasUnitWithRole(gameState, RoleComponent.Role.RUNNER));
    }

    @Test
    void testHasUnitWithRole_returnsFalseWhenNoPlayerUnits() {
        Entity enemy = createEnemyUnit(10, 2);
        engine.addEntity(enemy);

        assertFalse(UpgradeApplicator.hasUnitWithRole(gameState, RoleComponent.Role.SUPPORT));
    }

    @Test
    void testModifyStatsWhere_modifiesUnitsMatchingPredicate() {
        // Create units with varying HP
        Entity lowHp1 = createPlayerUnit(3, 2);
        Entity lowHp2 = createPlayerUnit(4, 2);
        Entity fullHp = createPlayerUnit(10, 2);

        engine.addEntity(lowHp1);
        engine.addEntity(lowHp2);
        engine.addEntity(fullHp);

        // Heal units with HP < 5
        UpgradeApplicator.modifyStatsWhere(gameState,
            entity -> {
                StatsComponent stats = entity.getComponent(StatsComponent.class);
                return stats != null && stats.hp < 5;
            },
            stats -> stats.hp = stats.maxHP
        );

        // Verify low HP units were healed
        assertEquals(3, lowHp1.getComponent(StatsComponent.class).hp);  // healed to maxHP
        assertEquals(4, lowHp2.getComponent(StatsComponent.class).hp);  // healed to maxHP

        // Verify full HP unit was not modified
        assertEquals(10, fullHp.getComponent(StatsComponent.class).hp);
    }

    @Test
    void testModifyStatsWhere_handlesComplexPredicate() {
        // Create units with roles
        Entity supportLowHp = createPlayerUnitWithRole(3, 2, RoleComponent.Role.SUPPORT);
        supportLowHp.getComponent(StatsComponent.class).maxHP = 10;

        Entity supportFullHp = createPlayerUnitWithRole(10, 2, RoleComponent.Role.SUPPORT);
        supportFullHp.getComponent(StatsComponent.class).maxHP = 10;

        Entity strikerLowHp = createPlayerUnitWithRole(3, 2, RoleComponent.Role.STRIKER);
        strikerLowHp.getComponent(StatsComponent.class).maxHP = 12;

        engine.addEntity(supportLowHp);
        engine.addEntity(supportFullHp);
        engine.addEntity(strikerLowHp);

        // Heal only SUPPORT units with HP < 50%
        UpgradeApplicator.modifyStatsWhere(gameState,
            entity -> {
                RoleComponent role = entity.getComponent(RoleComponent.class);
                StatsComponent stats = entity.getComponent(StatsComponent.class);
                return role != null && role.role == RoleComponent.Role.SUPPORT
                    && stats != null && stats.hp < stats.maxHP / 2;
            },
            stats -> stats.hp += 5
        );

        // Verify only low HP SUPPORT was healed
        assertEquals(8, supportLowHp.getComponent(StatsComponent.class).hp);  // 3 + 5
        assertEquals(10, supportFullHp.getComponent(StatsComponent.class).hp); // unchanged
        assertEquals(3, strikerLowHp.getComponent(StatsComponent.class).hp);  // unchanged (not SUPPORT)
    }

    @Test
    void testModifyStatsWhere_handlesNoMatchingUnits() {
        Entity unit = createPlayerUnit(10, 2);
        engine.addEntity(unit);

        // Predicate that never matches
        assertDoesNotThrow(() -> {
            UpgradeApplicator.modifyStatsWhere(gameState,
                entity -> false,
                stats -> stats.maxHP += 10
            );
        });

        // Unit should remain unmodified
        assertEquals(10, unit.getComponent(StatsComponent.class).maxHP);
    }

    // Helper methods

    private Entity createPlayerUnit(int hp, int ap) {
        Entity unit = new Entity();

        FactionComponent faction = new FactionComponent();
        faction.faction = FactionComponent.Faction.PLAYER;
        unit.add(faction);

        StatsComponent stats = new StatsComponent();
        stats.hp = hp;
        stats.maxHP = hp;
        stats.currentAP = ap;
        stats.maxAP = ap;
        unit.add(stats);

        // Required by GameState.getUnitsByFaction()
        unit.add(new UnitReferenceComponent());

        return unit;
    }

    private Entity createPlayerUnitWithRole(int hp, int ap, RoleComponent.Role role) {
        Entity unit = createPlayerUnit(hp, ap);
        unit.add(new RoleComponent(role));
        return unit;
    }

    private Entity createEnemyUnit(int hp, int ap) {
        Entity unit = new Entity();

        FactionComponent faction = new FactionComponent();
        faction.faction = FactionComponent.Faction.ENEMY;
        unit.add(faction);

        StatsComponent stats = new StatsComponent();
        stats.hp = hp;
        stats.maxHP = hp;
        stats.currentAP = ap;
        stats.maxAP = ap;
        unit.add(stats);

        // Required by GameState.getUnitsByFaction()
        unit.add(new UnitReferenceComponent());

        return unit;
    }
}

