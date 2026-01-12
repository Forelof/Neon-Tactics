package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.graphics.Texture;

/**
 * Component that stores a sprite texture for rendering a unit.
 * This allows units to be rendered with custom sprites instead of simple shapes.
 */
public class SpriteComponent implements Component {
    /** The texture to render for this unit */
    public Texture texture;

    public SpriteComponent(Texture texture) {
        this.texture = texture;
    }
}

