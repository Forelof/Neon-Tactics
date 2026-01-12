package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;

/**
 * Component that allows the next ability used by this entity to not end their turn.
 * This is consumed when the next ability is used.
 * Used by Support's "Focus" ability to enable double attacks.
 */
public class IgnoreNextEndTurnComponent implements Component {
    /**
     * If true, this buff has been consumed and should be removed.
     */
    public boolean consumed = false;
}

