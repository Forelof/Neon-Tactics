package com.keystone.tactics.systems;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.keystone.tactics.components.ScoreComponent;
import com.keystone.tactics.models.KillType;

import java.util.logging.Logger;

/**
 * Manages scoring system including kills, combos, and bonuses.
 * Tracks combo multipliers and special kill types.
 */
public class ScoringSystem extends EntitySystem {
    private static final Logger LOGGER = Logger.getLogger(ScoringSystem.class.getName());

    public static final int PERFECT_WAVE_BONUS = 1000;
    public static final int CHAIN_REACTION_BONUS = 500;
    public static final float COMBO_TIMEOUT = 5.0f;
    public static final int COMBO_THRESHOLD = 2;

    private ScoreComponent scoreComponent;

    public ScoringSystem() {
        super();
    }

    @Override
    public void addedToEngine(Engine engine) {
        Entity scoreEntity;
        super.addedToEngine(engine);

        ImmutableArray<Entity> scoreEntities = engine.getEntitiesFor(
            Family.all(ScoreComponent.class).get()
        );

        if (scoreEntities.size() > 0) {
            scoreEntity = scoreEntities.first();
            scoreComponent = scoreEntity.getComponent(ScoreComponent.class);
        } else {
            scoreEntity = new Entity();
            scoreComponent = new ScoreComponent();
            scoreEntity.add(scoreComponent);
            engine.addEntity(scoreEntity);
            LOGGER.info("Created new score entity");
        }
    }

    @Override
    public void update(float deltaTime) {
        if (scoreComponent == null) return;

        if (scoreComponent.currentCombo > 0) {
            scoreComponent.comboTimer += deltaTime;

            if (scoreComponent.comboTimer >= COMBO_TIMEOUT) {
                resetCombo();
            }
        }
    }

    /**
     * Register a kill and award points based on kill type.
     *
     * @param killType Type of kill
     * @return Points awarded
     */
    public int registerKill(KillType killType) {
        if (scoreComponent == null) return 0;

        scoreComponent.currentCombo++;
        scoreComponent.comboTimer = 0f;
        scoreComponent.totalKills++;

        if (scoreComponent.currentCombo > scoreComponent.maxCombo) {
            scoreComponent.maxCombo = scoreComponent.currentCombo;
        }

        switch (killType) {
            case KNOCKBACK, COLLISION:
                scoreComponent.knockbackKills++;
                break;
            case EXPLOSION:
                scoreComponent.explosionKills++;
                break;
            default:
                break;
        }

        int basePoints = killType.getBasePoints();
        int comboMultiplier = getComboMultiplier();
        int totalPoints = basePoints * comboMultiplier;

        scoreComponent.totalScore += totalPoints;

        return totalPoints;
    }

    /**
     * Award bonus points for special achievements.
     *
     * @param points Points to award
     */
    public void awardBonus(int points) {
        if (scoreComponent == null) return;

        scoreComponent.totalScore += points;
    }

    /**
     * Award perfect wave bonus (no units lost).
     */
    public void awardPerfectWave() {
        if (scoreComponent == null) return;

        scoreComponent.perfectWaves++;
        awardBonus(PERFECT_WAVE_BONUS);
    }

    /**
     * Award chain reaction bonus (multiple explosion kills in sequence).
     *
     * @param chainLength Number of enemies in chain
     */
    public void awardChainReaction(int chainLength) {
        if (scoreComponent == null) return;

        scoreComponent.chainReactionBonuses++;
        int bonus = CHAIN_REACTION_BONUS * chainLength;
        awardBonus(bonus);
    }

    /**
     * Reset the combo counter.
     */
    public void resetCombo() {
        if (scoreComponent == null) return;

        scoreComponent.currentCombo = 0;
        scoreComponent.comboTimer = 0f;
    }

    /**
     * Get current combo multiplier based on combo count.
     */
    public int getComboMultiplier() {
        if (scoreComponent == null || scoreComponent.currentCombo < COMBO_THRESHOLD) {
            return 1;
        }

        return 1 + (scoreComponent.currentCombo / 3);
    }

    /**
     * Get the score component for reading score data.
     */
    public ScoreComponent getScoreComponent() {
        return scoreComponent;
    }

    /**
     * Get total score.
     */
    public int getTotalScore() {
        return scoreComponent != null ? scoreComponent.totalScore : 0;
    }

    /**
     * Get current combo count.
     */
    public int getCurrentCombo() {
        return scoreComponent != null ? scoreComponent.currentCombo : 0;
    }

}

