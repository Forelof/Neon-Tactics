package com.keystone.tactics.utilities;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.PositionComponent;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for TargetFinderUtils utility class.
 * Tests distance calculations and target filtering methods.
 */
class TargetFinderUtilsTest {

    @Test
    void testGetPosition_withValidEntity() {
        Entity entity = createEntityAt(5, 10);

        Optional<PositionComponent> pos = TargetFinderUtils.getPosition(entity);

        assertTrue(pos.isPresent());
        assertEquals(5, pos.get().x);
        assertEquals(10, pos.get().y);
    }

    @Test
    void testGetPosition_withNullEntity() {
        Optional<PositionComponent> pos = TargetFinderUtils.getPosition(null);
        assertFalse(pos.isPresent());
    }

    @Test
    void testGetPosition_withEntityWithoutPosition() {
        Entity entity = new Entity();

        Optional<PositionComponent> pos = TargetFinderUtils.getPosition(entity);

        assertFalse(pos.isPresent());
    }

    @Test
    void testManhattanDistance_samePosition() {
        Entity a = createEntityAt(5, 5);
        Entity b = createEntityAt(5, 5);

        assertEquals(0, TargetFinderUtils.manhattanDistance(a, b));
    }

    @Test
    void testManhattanDistance_horizontal() {
        Entity a = createEntityAt(0, 5);
        Entity b = createEntityAt(3, 5);

        assertEquals(3, TargetFinderUtils.manhattanDistance(a, b));
    }

    @Test
    void testManhattanDistance_vertical() {
        Entity a = createEntityAt(5, 0);
        Entity b = createEntityAt(5, 4);

        assertEquals(4, TargetFinderUtils.manhattanDistance(a, b));
    }

    @Test
    void testManhattanDistance_diagonal() {
        Entity a = createEntityAt(0, 0);
        Entity b = createEntityAt(3, 4);

        assertEquals(7, TargetFinderUtils.manhattanDistance(a, b)); // 3 + 4
    }

    @Test
    void testManhattanDistance_negativeDirection() {
        Entity a = createEntityAt(10, 10);
        Entity b = createEntityAt(7, 6);

        assertEquals(7, TargetFinderUtils.manhattanDistance(a, b)); // 3 + 4
    }

    @Test
    void testManhattanDistance_withNullEntity() {
        Entity a = createEntityAt(5, 5);

        assertEquals(-1, TargetFinderUtils.manhattanDistance(null, a));
        assertEquals(-1, TargetFinderUtils.manhattanDistance(a, null));
        assertEquals(-1, TargetFinderUtils.manhattanDistance(null, null));
    }

    @Test
    void testManhattanDistance_withEntityWithoutPosition() {
        Entity validEntity = createEntityAt(5, 5);
        Entity invalidEntity = new Entity();

        assertEquals(-1, TargetFinderUtils.manhattanDistance(validEntity, invalidEntity));
        assertEquals(-1, TargetFinderUtils.manhattanDistance(invalidEntity, validEntity));
    }

    @Test
    void testManhattanDistance_toCoordinates() {
        Entity entity = createEntityAt(5, 5);

        assertEquals(0, TargetFinderUtils.manhattanDistance(entity, 5, 5));
        assertEquals(3, TargetFinderUtils.manhattanDistance(entity, 8, 5));
        assertEquals(6, TargetFinderUtils.manhattanDistance(entity, 2, 2)); // |5-2| + |5-2| = 3 + 3 = 6
    }

    @Test
    void testManhattanDistance_toCoordinates_nullEntity() {
        assertEquals(-1, TargetFinderUtils.manhattanDistance(null, 5, 5));
    }

    @Test
    void testFindUnitsWithinRange_emptyList() {
        Entity source = createEntityAt(5, 5);
        List<Entity> candidates = List.of();

        List<Entity> result = TargetFinderUtils.findUnitsWithinRange(source, candidates, 3);

        assertTrue(result.isEmpty());
    }

    @Test
    void testFindUnitsWithinRange_allInRange() {
        Entity source = createEntityAt(5, 5);
        Entity target1 = createEntityAt(5, 6); // distance 1
        Entity target2 = createEntityAt(6, 5); // distance 1
        Entity target3 = createEntityAt(7, 7); // distance 4

        List<Entity> candidates = Arrays.asList(target1, target2, target3);
        List<Entity> result = TargetFinderUtils.findUnitsWithinRange(source, candidates, 5);

        assertEquals(3, result.size());
        assertTrue(result.contains(target1));
        assertTrue(result.contains(target2));
        assertTrue(result.contains(target3));
    }

    @Test
    void testFindUnitsWithinRange_someOutOfRange() {
        Entity source = createEntityAt(5, 5);
        Entity near1 = createEntityAt(5, 6); // distance 1
        Entity near2 = createEntityAt(6, 6); // distance 2
        Entity far = createEntityAt(10, 10); // distance 10

        List<Entity> candidates = Arrays.asList(near1, near2, far);
        List<Entity> result = TargetFinderUtils.findUnitsWithinRange(source, candidates, 3);

        assertEquals(2, result.size());
        assertTrue(result.contains(near1));
        assertTrue(result.contains(near2));
        assertFalse(result.contains(far));
    }

    @Test
    void testFindUnitsWithinRange_exactRange() {
        Entity source = createEntityAt(0, 0);
        Entity exactRange = createEntityAt(3, 0); // distance 3

        List<Entity> candidates = List.of(exactRange);

        // Should be included when range is 3
        List<Entity> result1 = TargetFinderUtils.findUnitsWithinRange(source, candidates, 3);
        assertEquals(1, result1.size());

        // Should not be included when range is 2
        List<Entity> result2 = TargetFinderUtils.findUnitsWithinRange(source, candidates, 2);
        assertEquals(0, result2.size());
    }

    @Test
    void testFindUnitsWithinRange_withFaction() {
        Entity source = createEntityAt(5, 5);
        Entity player1 = createEntityAt(5, 6, FactionComponent.Faction.PLAYER);
        Entity player2 = createEntityAt(6, 5, FactionComponent.Faction.PLAYER);
        Entity enemy = createEntityAt(7, 5, FactionComponent.Faction.ENEMY);

        List<Entity> candidates = Arrays.asList(player1, player2, enemy);

        List<Entity> players = TargetFinderUtils.findUnitsWithinRange(
            source, candidates, 5, FactionComponent.Faction.PLAYER
        );

        assertEquals(2, players.size());
        assertTrue(players.contains(player1));
        assertTrue(players.contains(player2));
        assertFalse(players.contains(enemy));
    }

    @Test
    void testFindUnitsWithinRange_withFaction_outOfRange() {
        Entity source = createEntityAt(0, 0);
        Entity nearPlayer = createEntityAt(1, 1, FactionComponent.Faction.PLAYER); // distance 2
        Entity farPlayer = createEntityAt(5, 5, FactionComponent.Faction.PLAYER); // distance 10

        List<Entity> candidates = Arrays.asList(nearPlayer, farPlayer);
        List<Entity> result = TargetFinderUtils.findUnitsWithinRange(
            source, candidates, 3, FactionComponent.Faction.PLAYER
        );

        assertEquals(1, result.size());
        assertTrue(result.contains(nearPlayer));
        assertFalse(result.contains(farPlayer));
    }

    @Test
    void testFindUnitsWithinRange_nullHandling() {
        Entity source = createEntityAt(5, 5);
        List<Entity> candidates = List.of(createEntityAt(6, 6));

        assertTrue(TargetFinderUtils.findUnitsWithinRange(null, candidates, 3).isEmpty());
        assertTrue(TargetFinderUtils.findUnitsWithinRange(source, null, 3).isEmpty());
        assertTrue(TargetFinderUtils.findUnitsWithinRange(null, null, 3).isEmpty());
    }

    @Test
    void testFindNearest_singleCandidate() {
        Entity source = createEntityAt(5, 5);
        Entity target = createEntityAt(7, 7);

        Optional<Entity> nearest = TargetFinderUtils.findNearest(source, List.of(target));

        assertTrue(nearest.isPresent());
        assertEquals(target, nearest.get());
    }

    @Test
    void testFindNearest_multipleCandidates() {
        Entity source = createEntityAt(5, 5);
        Entity near = createEntityAt(5, 6); // distance 1
        Entity medium = createEntityAt(7, 7); // distance 4
        Entity far = createEntityAt(10, 10); // distance 10

        List<Entity> candidates = Arrays.asList(far, medium, near);
        Optional<Entity> nearest = TargetFinderUtils.findNearest(source, candidates);

        assertTrue(nearest.isPresent());
        assertEquals(near, nearest.get());
    }

    @Test
    void testFindNearest_emptyList() {
        Entity source = createEntityAt(5, 5);

        Optional<Entity> nearest = TargetFinderUtils.findNearest(source, List.of());

        assertFalse(nearest.isPresent());
    }

    @Test
    void testFindNearest_nullHandling() {
        Entity source = createEntityAt(5, 5);
        List<Entity> candidates = List.of(createEntityAt(6, 6));

        assertFalse(TargetFinderUtils.findNearest(null, candidates).isPresent());
        assertFalse(TargetFinderUtils.findNearest(source, null).isPresent());
    }

    @Test
    void testFindNearest_withFaction() {
        Entity source = createEntityAt(5, 5);
        Entity nearPlayer = createEntityAt(5, 6, FactionComponent.Faction.PLAYER); // distance 1
        Entity farPlayer = createEntityAt(10, 10, FactionComponent.Faction.PLAYER); // distance 10
        Entity nearEnemy = createEntityAt(5, 7, FactionComponent.Faction.ENEMY); // distance 2

        List<Entity> candidates = Arrays.asList(nearEnemy, farPlayer, nearPlayer);

        Optional<Entity> nearest = TargetFinderUtils.findNearest(
            source, candidates, FactionComponent.Faction.PLAYER
        );

        assertTrue(nearest.isPresent());
        assertEquals(nearPlayer, nearest.get());
    }

    @Test
    void testAreAdjacent_horizontallyAdjacent() {
        Entity a = createEntityAt(5, 5);
        Entity b = createEntityAt(6, 5);

        assertTrue(TargetFinderUtils.areAdjacent(a, b));
        assertTrue(TargetFinderUtils.areAdjacent(b, a));
    }

    @Test
    void testAreAdjacent_verticallyAdjacent() {
        Entity a = createEntityAt(5, 5);
        Entity b = createEntityAt(5, 6);

        assertTrue(TargetFinderUtils.areAdjacent(a, b));
    }

    @Test
    void testAreAdjacent_notAdjacent() {
        Entity a = createEntityAt(5, 5);
        Entity diagonal = createEntityAt(6, 6); // distance 2
        Entity far = createEntityAt(10, 10); // distance 10

        assertFalse(TargetFinderUtils.areAdjacent(a, diagonal));
        assertFalse(TargetFinderUtils.areAdjacent(a, far));
    }

    @Test
    void testIsWithinRange_true() {
        Entity entity = createEntityAt(5, 5);

        assertTrue(TargetFinderUtils.isWithinRange(entity, 5, 5, 0)); // same position
        assertTrue(TargetFinderUtils.isWithinRange(entity, 7, 5, 2)); // distance 2, range 2
        assertTrue(TargetFinderUtils.isWithinRange(entity, 8, 8, 10)); // distance 6, range 10
    }

    @Test
    void testIsWithinRange_false() {
        Entity entity = createEntityAt(5, 5);

        assertFalse(TargetFinderUtils.isWithinRange(entity, 10, 10, 5)); // distance 10, range 5
        assertFalse(TargetFinderUtils.isWithinRange(entity, 7, 5, 1)); // distance 2, range 1
    }

    @Test
    void testIsWithinRange_nullEntity() {
        assertFalse(TargetFinderUtils.isWithinRange(null, 5, 5, 3));
    }

    // Helper methods

    private Entity createEntityAt(int x, int y) {
        Entity entity = new Entity();
        PositionComponent pos = new PositionComponent();
        pos.x = x;
        pos.y = y;
        entity.add(pos);
        return entity;
    }

    private Entity createEntityAt(int x, int y, FactionComponent.Faction faction) {
        Entity entity = createEntityAt(x, y);
        FactionComponent factionComp = new FactionComponent();
        factionComp.faction = faction;
        entity.add(factionComp);
        return entity;
    }
}

