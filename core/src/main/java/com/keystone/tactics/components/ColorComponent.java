package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.graphics.Color;

/**
 * ColorComponent stores the visual color of a unit for rendering distinct squad members.
 * Supports neon aesthetic with RGB color values.
 */
public class ColorComponent implements Component {
    /** The color to render this unit. Default is white. */
    public Color color;

    public ColorComponent(Color color) {
        this.color = new Color(color);
    }
}

