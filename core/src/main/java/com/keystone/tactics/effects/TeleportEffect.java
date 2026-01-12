package com.keystone.tactics.effects;

import com.badlogic.ashley.core.Entity;
import com.keystone.tactics.components.PositionComponent;
import com.keystone.tactics.interfaces.Effect;
import com.keystone.tactics.interfaces.Target;
import com.keystone.tactics.models.GameState;
import com.keystone.tactics.systems.GridSystem;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Teleport effect that instantly moves the user to a target tile.
 * Used for mobility abilities like Phase Shift.
 */
public class TeleportEffect implements Effect {
    private static final Logger LOGGER = Logger.getLogger(TeleportEffect.class.getName());

    private final boolean endsTurn;

    public TeleportEffect(boolean endsTurn) {
        this.endsTurn = endsTurn;
    }

    @Override
    public void apply(Entity userEntity, Target target, GameState state) {
        if (userEntity == null || target == null || state == null) return;

        Integer targetX = target.getX();
        Integer targetY = target.getY();

        if (targetX == null || targetY == null) return;

        if (!isValidTeleportTile(targetX, targetY, state)) {
            LOGGER.fine("Cannot teleport to occupied or invalid tile");
            return;
        }

        PositionComponent userPos = userEntity.getComponent(PositionComponent.class);
        if (userPos == null) return;

        GridSystem gridSystem = state.getEngine().getSystem(GridSystem.class);
        if (gridSystem != null) {
            gridSystem.setOccupant(userPos.x, userPos.y, null);
            gridSystem.setOccupant(targetX, targetY, userEntity);
        }

        userPos.x = targetX;
        userPos.y = targetY;

        if (LOGGER.isLoggable(Level.FINE)) {
            LOGGER.fine(String.format("Teleported to (%d,%d)", targetX, targetY));
        }

        if (endsTurn) {
            EndTurnHelper.endTurnForUser(userEntity);
        }
    }

    private boolean isValidTeleportTile(int x, int y, GameState state) {
        if (state == null || state.getEngine() == null) return false;

        GridSystem gridSystem = state.getEngine().getSystem(GridSystem.class);
        if (gridSystem == null) return false;

        Entity tileEntity = gridSystem.getTileEntity(x, y);
        if (tileEntity == null) return false;

        var tileComp = tileEntity.getComponent(com.keystone.tactics.components.TileComponent.class);
        if (tileComp == null || !tileComp.walkable) return false;

        Entity occupant = gridSystem.getOccupantEntity(x, y);
        return occupant == null;
    }
}

