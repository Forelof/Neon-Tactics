package com.keystone.tactics.rendering;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;

public interface ShapeProxy {
    void begin(ShapeRenderer.ShapeType type);
    void end();
    void setColor(Color color);
    void circle(float x, float y, float radius);
    void rect(float x, float y, float width, float height);
    void dispose();
    Matrix4 getProjectionMatrix();
    void updateMatrices();
}

record ShapeRendererProxy(ShapeRenderer sr) implements ShapeProxy {
    @Override
    public void begin(ShapeRenderer.ShapeType type) {
        sr.begin(type);
    }

    @Override
    public void end() {
        sr.end();
    }

    @Override
    public void setColor(Color color) {
        sr.setColor(color);
    }

    @Override
    public void circle(float x, float y, float radius) {
        sr.circle(x, y, radius);
    }

    @Override
    public void rect(float x, float y, float width, float height) {
        sr.rect(x, y, width, height);
    }

    @Override
    public void dispose() {
        sr.dispose();
    }

    @Override
    public Matrix4 getProjectionMatrix() {
        return sr.getProjectionMatrix();
    }

    @Override
    public void updateMatrices() {
        sr.updateMatrices();
    }
}
