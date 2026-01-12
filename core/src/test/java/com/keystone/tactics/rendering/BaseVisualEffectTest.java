package com.keystone.tactics.rendering;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for BaseVisualEffect abstract class.
 * Tests timing logic and progress calculations.
 */
class BaseVisualEffectTest {

    private TestVisualEffect effect;

    @BeforeEach
    void setUp() {
        effect = new TestVisualEffect(1.0f); // 1 second duration
    }

    @Test
    void testInitialState() {
        assertEquals(0f, effect.elapsed);
        assertEquals(1.0f, effect.duration);
        assertFalse(effect.isFinished());
    }

    @Test
    void testUpdate() {
        effect.update(0.5f);
        assertEquals(0.5f, effect.elapsed, 0.001f);
        assertFalse(effect.isFinished());

        effect.update(0.3f);
        assertEquals(0.8f, effect.elapsed, 0.001f);
        assertFalse(effect.isFinished());

        effect.update(0.3f);
        assertEquals(1.1f, effect.elapsed, 0.001f);
        assertTrue(effect.isFinished());
    }

    @Test
    void testIsFinishedExactDuration() {
        effect.update(1.0f);
        assertTrue(effect.isFinished());
    }

    @Test
    void testIsFinishedBeforeDuration() {
        effect.update(0.99f);
        assertFalse(effect.isFinished());
    }

    @Test
    void testIsFinishedAfterDuration() {
        effect.update(1.5f);
        assertTrue(effect.isFinished());
    }

    @Test
    void testGetProgressAtStart() {
        assertEquals(0.0f, effect.getProgress(), 0.001f);
    }

    @Test
    void testGetProgressMidway() {
        effect.update(0.5f);
        assertEquals(0.5f, effect.getProgress(), 0.001f);
    }

    @Test
    void testGetProgressAtEnd() {
        effect.update(1.0f);
        assertEquals(1.0f, effect.getProgress(), 0.001f);
    }

    @Test
    void testGetProgressBeyondEnd() {
        effect.update(1.5f);
        assertEquals(1.0f, effect.getProgress(), 0.001f); // Should clamp to 1.0
    }

    @Test
    void testGetProgressQuarterWay() {
        effect.update(0.25f);
        assertEquals(0.25f, effect.getProgress(), 0.001f);
    }

    @Test
    void testGetProgressThreeQuartersWay() {
        effect.update(0.75f);
        assertEquals(0.75f, effect.getProgress(), 0.001f);
    }

    @Test
    void testGetFadeOutAlphaAtStart() {
        assertEquals(1.0f, effect.getFadeOutAlpha(), 0.001f);
    }

    @Test
    void testGetFadeOutAlphaMidway() {
        effect.update(0.5f);
        assertEquals(0.5f, effect.getFadeOutAlpha(), 0.001f);
    }

    @Test
    void testGetFadeOutAlphaAtEnd() {
        effect.update(1.0f);
        assertEquals(0.0f, effect.getFadeOutAlpha(), 0.001f);
    }

    @Test
    void testGetFadeOutAlphaBeyondEnd() {
        effect.update(1.5f);
        assertEquals(0.0f, effect.getFadeOutAlpha(), 0.001f);
    }

    @Test
    void testGetFadeInAlphaAtStart() {
        assertEquals(0.0f, effect.getFadeInAlpha(), 0.001f);
    }

    @Test
    void testGetFadeInAlphaMidway() {
        effect.update(0.5f);
        assertEquals(0.5f, effect.getFadeInAlpha(), 0.001f);
    }

    @Test
    void testGetFadeInAlphaAtEnd() {
        effect.update(1.0f);
        assertEquals(1.0f, effect.getFadeInAlpha(), 0.001f);
    }

    @Test
    void testGetFadeInAlphaBeyondEnd() {
        effect.update(1.5f);
        assertEquals(1.0f, effect.getFadeInAlpha(), 0.001f);
    }

    @Test
    void testMultipleUpdates() {
        effect.update(0.1f);
        effect.update(0.2f);
        effect.update(0.3f);

        assertEquals(0.6f, effect.elapsed, 0.001f);
        assertEquals(0.6f, effect.getProgress(), 0.001f);
        assertEquals(0.4f, effect.getFadeOutAlpha(), 0.001f);
        assertEquals(0.6f, effect.getFadeInAlpha(), 0.001f);
        assertFalse(effect.isFinished());
    }

    @Test
    void testShortDurationEffect() {
        TestVisualEffect shortEffect = new TestVisualEffect(0.1f);

        shortEffect.update(0.05f);
        assertEquals(0.5f, shortEffect.getProgress(), 0.001f);
        assertFalse(shortEffect.isFinished());

        shortEffect.update(0.06f);
        assertTrue(shortEffect.isFinished());
        assertEquals(1.0f, shortEffect.getProgress(), 0.001f);
    }

    @Test
    void testLongDurationEffect() {
        TestVisualEffect longEffect = new TestVisualEffect(10.0f);

        longEffect.update(5.0f);
        assertEquals(0.5f, longEffect.getProgress(), 0.001f);
        assertFalse(longEffect.isFinished());

        longEffect.update(5.0f);
        assertTrue(longEffect.isFinished());
    }

    @Test
    void testZeroDeltaUpdate() {
        effect.update(0.0f);
        assertEquals(0.0f, effect.elapsed, 0.001f);
        assertFalse(effect.isFinished());
    }

    @Test
    void testProgressLinearProgression() {
        // Verify progress increases linearly
        effect.update(0.1f);
        float progress1 = effect.getProgress();

        effect.update(0.1f);
        float progress2 = effect.getProgress();

        effect.update(0.1f);
        float progress3 = effect.getProgress();

        assertEquals(0.1f, progress1, 0.001f);
        assertEquals(0.2f, progress2, 0.001f);
        assertEquals(0.3f, progress3, 0.001f);

        // Verify linear relationship
        assertEquals(progress2 - progress1, progress3 - progress2, 0.001f);
    }

    @Test
    void testFadeOutInverseOfFadeIn() {
        effect.update(0.3f);

        float fadeIn = effect.getFadeInAlpha();
        float fadeOut = effect.getFadeOutAlpha();

        assertEquals(1.0f, fadeIn + fadeOut, 0.001f);
    }

    // Test implementation of BaseVisualEffect
    private static class TestVisualEffect extends BaseVisualEffect {
        public TestVisualEffect(float duration) {
            super(duration);
        }

        @Override
        public void render(ShapeRenderer shapeRenderer, int originX, int originY, float cellSize) {
            // No-op for testing
        }
    }
}

