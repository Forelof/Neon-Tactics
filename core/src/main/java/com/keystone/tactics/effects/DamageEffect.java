package com.keystone.tactics.effects;

import com.keystone.tactics.interfaces.Effect;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.models.GameState;
import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.StatsComponent;
import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.components.FactionComponent;
import com.keystone.tactics.components.EnemyTypeComponent;
import com.keystone.tactics.components.StatusComponent;
import com.keystone.tactics.components.HazardComponent;
import com.keystone.tactics.enemies.EnemyType;
import com.keystone.tactics.models.KillType;
import com.keystone.tactics.systems.HazardSystem;
import com.keystone.tactics.systems.ScoringSystem;
import com.keystone.tactics.audio.AudioManager;
import com.keystone.tactics.utilities.StatusEffectDamageModifier;
import com.keystone.tactics.utilities.UpgradeDamageModifier;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ECS-aware damage effect: operates fully on entities and ECS components.
 * Triggers death effects like Bomber explosions.
 */
public class DamageEffect implements Effect {
    private static final Logger LOGGER = Logger.getLogger(DamageEffect.class.getName());

    private final int amount;
    private final boolean endsTurn;

    public DamageEffect(int amount, boolean endsTurn) {
        this.amount = amount;
        this.endsTurn = endsTurn;
    }

    @Override
    public void apply(Entity userEntity, Target target, GameState state) {
        if (target == null) return;

        Entity targetEntity = target.entity();

        int finalDamage = calculateDamage(userEntity, targetEntity, state);

        if (targetEntity != null) {
            applyToEntity(userEntity, targetEntity, state, finalDamage);
        } else {
            applyToNonEntityTarget(target, state, finalDamage);
        }

        if (endsTurn && userEntity != null) {
            EndTurnHelper.endTurnForUser(userEntity);
        }
    }

    /**
     * Calculate damage including:
     * - BUFF_ATTACK and DEBUFF_ATTACK status effects on the user
     * - Sharpened Strikes upgrade charges
     * - Support Uplink damage bonus
     * - Runner's Mark damage bonus
     * - Combo Amplifier bonus for multi-hit enemies
     * Ensures minimum damage of 1.
     */
    private int calculateDamage(Entity userEntity, Entity targetEntity, GameState state) {
        int finalDamage = amount;

        if (userEntity != null) {
            finalDamage += StatusEffectDamageModifier.calculateAttackModifier(userEntity);
        }

        finalDamage += UpgradeDamageModifier.calculateUpgradeBonus(userEntity, targetEntity, state);

        return Math.max(1, finalDamage);
    }

    /**
     * Apply damage reduction from SHIELD status effects on the target entity.
     * Reduces incoming damage by the shield magnitude, ensuring minimum of 1 damage.
     */
    private int applyShieldReduction(Entity targetEntity, int incomingDamage) {
        return StatusEffectDamageModifier.applyShieldReduction(targetEntity, incomingDamage);
    }

    /**
     * Apply damage amplification from VULNERABLE status effects on the target entity.
     * Increases incoming damage by the vulnerability magnitude.
     */
    private int applyVulnerabilityAmplification(Entity targetEntity, int incomingDamage) {
        return StatusEffectDamageModifier.applyVulnerabilityAmplification(targetEntity, incomingDamage);
    }

    private void applyToEntity(Entity userEntity, Entity targetEntity, GameState state, int finalDamage) {
        try {
            StatsComponent sc = targetEntity.getComponent(StatsComponent.class);
            if (sc == null) return;

            int damageAfterVulnerability = applyVulnerabilityAmplification(targetEntity, finalDamage);

            int damageAfterShield = applyShieldReduction(targetEntity, damageAfterVulnerability);

            int oldHp = sc.hp;
            sc.hp = Math.max(0, sc.hp - damageAfterShield);

            playHitSound(state);

            triggerDamageFlashEffect(targetEntity, state);

            if (state != null && state.isUpgradeActive("emergency_barrier")) {
                float hpPercent = (float) sc.hp / sc.maxHP;
                if (hpPercent < 0.5f && oldHp >= sc.maxHP * 0.5f) {
                    com.keystone.tactics.components.UpgradeComponent upgradeComp =
                        targetEntity.getComponent(com.keystone.tactics.components.UpgradeComponent.class);
                    if (upgradeComp == null) {
                        upgradeComp = new com.keystone.tactics.components.UpgradeComponent();
                        targetEntity.add(upgradeComp);
                    }

                    if (!upgradeComp.emergencyBarrierTriggered) {
                        StatusComponent statusComp = targetEntity.getComponent(StatusComponent.class);
                        if (statusComp == null) {
                            statusComp = new StatusComponent();
                            targetEntity.add(statusComp);
                        }
                        statusComp.statusEffects.add(new com.keystone.tactics.models.StatusEffect(
                            StatusEffectType.SHIELD, 8, 3
                        ));
                        upgradeComp.emergencyBarrierTriggered = true;
                        LOGGER.info("Emergency Barrier triggered! Shield 3 applied");
                    }
                }
            }

            if (state != null && state.isUpgradeActive("overload_rounds") && userEntity != null) {
                StatusComponent targetStatus = targetEntity.getComponent(StatusComponent.class);
                if (targetStatus == null) {
                    targetStatus = new StatusComponent();
                    targetEntity.add(targetStatus);
                }
                targetStatus.statusEffects.add(new com.keystone.tactics.models.StatusEffect(
                    StatusEffectType.VULNERABLE, 1, 1
                ));
                LOGGER.fine("Overload Rounds: Applied Vulnerable 1");
            }

            if (state != null && state.isUpgradeActive("runners_mark") && userEntity != null) {
                com.keystone.tactics.components.RoleComponent roleComp =
                    userEntity.getComponent(com.keystone.tactics.components.RoleComponent.class);
                if (roleComp != null && roleComp.role == com.keystone.tactics.components.RoleComponent.Role.RUNNER) {
                    com.keystone.tactics.components.UpgradeComponent targetUpgrade =
                        targetEntity.getComponent(com.keystone.tactics.components.UpgradeComponent.class);
                    if (targetUpgrade == null) {
                        targetUpgrade = new com.keystone.tactics.components.UpgradeComponent();
                        targetEntity.add(targetUpgrade);
                    }
                    targetUpgrade.hasRunnersMarkDebuff = true;
                    LOGGER.fine("Runner's Mark: Enemy marked for +1 damage");
                }
            }

            if (sc.hp == 0 && oldHp > 0) {
                if (state != null && state.getEngine() != null) {
                    FactionComponent userFaction = userEntity != null ? userEntity.getComponent(FactionComponent.class) : null;
                    FactionComponent targetFaction = targetEntity.getComponent(FactionComponent.class);

                    boolean isPlayerKilledEnemy = (userFaction != null && userFaction.faction == FactionComponent.Faction.PLAYER) &&
                                                   (targetFaction != null && targetFaction.faction == FactionComponent.Faction.ENEMY);

                    if (isPlayerKilledEnemy) {
                        ScoringSystem scoringSystem = state.getEngine().getSystem(ScoringSystem.class);
                        if (scoringSystem != null) {
                            int points = scoringSystem.registerKill(KillType.NORMAL);

                            if (state.getEffectRenderer() != null) {
                                PositionComponent pc = targetEntity.getComponent(PositionComponent.class);
                                if (pc != null) {
                                    state.getEffectRenderer().addScorePopup(
                                        pc.x, pc.y, points, "Normal"
                                    );

                                    int comboCount = scoringSystem.getCurrentCombo();
                                    if (comboCount >= ScoringSystem.COMBO_THRESHOLD) {
                                        int multiplier = scoringSystem.getComboMultiplier();
                                        state.getEffectRenderer().addComboPopup(
                                            pc.x, pc.y, comboCount, multiplier
                                        );
                                    }
                                }
                            }
                        }
                    }
                }

                triggerDeathEffects(targetEntity, state);
                removeEntitySafely(targetEntity, state);
            }
        } catch (Exception ex) {
            LOGGER.log(Level.FINE, "DamageEffect failed applying to entity", ex);
        }
    }

    /**
     * Trigger a damage flash visual effect at the entity's position.
     */
    private void triggerDamageFlashEffect(Entity ent, GameState state) {
        if (ent == null || state == null) return;

        PositionComponent pc = ent.getComponent(PositionComponent.class);
        if (pc != null && state.getEffectRenderer() != null) {
            state.getEffectRenderer().addDamageFlash(pc.x, pc.y);
        }
    }

    /**
     * Trigger death effects for entities (like Bomber explosions and health kit drops).
     */
    private void triggerDeathEffects(Entity ent, GameState state) {
        if (ent == null || state == null) return;

        FactionComponent fc = ent.getComponent(FactionComponent.class);
        if (fc != null && fc.faction == FactionComponent.Faction.ENEMY) {
            PositionComponent pc = ent.getComponent(PositionComponent.class);
            if (pc != null && state.getEngine() != null) {
                com.keystone.tactics.systems.HealthKitSystem healthKitSystem =
                    state.getEngine().getSystem(com.keystone.tactics.systems.HealthKitSystem.class);
                if (healthKitSystem != null) {
                    healthKitSystem.trySpawnHealthKit(pc.x, pc.y);
                }
            }
        }

        EnemyTypeComponent enemyType = ent.getComponent(EnemyTypeComponent.class);
        if (enemyType != null && enemyType.enemyType == EnemyType.BOMBER) {
            triggerBomberExplosion(ent, state);
        }
    }

    /**
     * Create explosion hazard when Bomber dies.
     */
    private void triggerBomberExplosion(Entity bomber, GameState state) {
        PositionComponent pos = bomber.getComponent(PositionComponent.class);
        if (pos == null) return;

        if (state.getEngine() == null) return;

        playExplosionSound(state);

        if (state.getEffectRenderer() != null) {
            state.getEffectRenderer().addExplosion(pos.x, pos.y, 1);
        }

        HazardSystem hazardSystem = state.getEngine().getSystem(HazardSystem.class);
        if (hazardSystem == null) {
            LOGGER.warning("HazardSystem not found - cannot create bomber explosion");
            return;
        }

        int explosionRadius = 1;
        int explosionDamage = 3;
        int explosionDuration = 1;

        for (int dx = -explosionRadius; dx <= explosionRadius; dx++) {
            for (int dy = -explosionRadius; dy <= explosionRadius; dy++) {
                int distance = Math.abs(dx) + Math.abs(dy);
                if (distance > explosionRadius) continue;

                int hazardX = pos.x + dx;
                int hazardY = pos.y + dy;

                hazardSystem.createHazard(hazardX, hazardY,
                    HazardComponent.HazardType.EXPLOSION,
                    explosionDamage, explosionDuration);
            }
        }
    }

    private void removeEntitySafely(Entity ent, GameState state) {
        if (state == null) return;
        try {
            if (state.getEngine() != null) {
                com.keystone.tactics.systems.GridSystem gridSystem =
                    state.getEngine().getSystem(com.keystone.tactics.systems.GridSystem.class);

                if (gridSystem != null) {
                    PositionComponent pc = ent.getComponent(PositionComponent.class);
                    if (pc != null) {
                        gridSystem.setOccupant(pc.x, pc.y, null);
                    }
                }

                state.getEngine().removeEntity(ent);
            }
        } catch (Exception ex) {
            LOGGER.log(Level.FINE, "Failed to remove entity after HP reached 0", ex);
        }
    }

    private void applyToNonEntityTarget(Target target, GameState state, int finalDamage) {
        if (state == null) return;
        try {
            state.dealDamageToTarget(target, finalDamage);
        } catch (Exception ex) {
            LOGGER.log(Level.FINE, "Failed to deal damage to non-entity target", ex);
        }
    }

    /**
     * Play hit sound effect.
     */
    private void playHitSound(GameState state) {
        if (state == null) return;
        try {
            AudioManager audioManager = state.getAudioManager();
            if (audioManager != null) {
                audioManager.play(AudioManager.SoundEffect.HIT);
            }
        } catch (Exception ex) {
            LOGGER.log(Level.FINE, "Failed to play hit sound", ex);
        }
    }

    /**
     * Play explosion sound effect.
     */
    private void playExplosionSound(GameState state) {
        if (state == null) return;
        try {
            AudioManager audioManager = state.getAudioManager();
            if (audioManager != null) {
                audioManager.play(AudioManager.SoundEffect.EXPLOSION);
            }
        } catch (Exception ex) {
            LOGGER.log(Level.FINE, "Failed to play explosion sound", ex);
        }
    }
}
