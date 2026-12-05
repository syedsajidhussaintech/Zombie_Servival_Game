package com.zombiesurvival.engine;

import javafx.geometry.Point2D;

import java.util.Random;

/**
 * 2D Camera with smooth lerping, screen bounds clamping, and procedural screen shake.
 */
public class Camera2D {
    private double x;
    private double y;
    private double viewportWidth;
    private double viewportHeight;

    private double shakeIntensity = 0.0;
    private double shakeOffsetX = 0.0;
    private double shakeOffsetY = 0.0;
    private final Random random = new Random();

    public Camera2D(double initialX, double initialY, double viewportWidth, double viewportHeight) {
        this.x = initialX;
        this.y = initialY;
        this.viewportWidth = viewportWidth;
        this.viewportHeight = viewportHeight;
    }

    public void update(double targetX, double targetY, double mapWidth, double mapHeight, double deltaTime) {
        // Smooth lerp tracking (lerp factor ~ 9.0)
        double lerpFactor = Math.min(1.0, 9.0 * deltaTime);
        this.x += (targetX - this.x) * lerpFactor;
        this.y += (targetY - this.y) * lerpFactor;

        // Apply screen shake
        if (shakeIntensity > 0.01) {
            shakeOffsetX = (random.nextDouble() - 0.5) * 2.0 * shakeIntensity;
            shakeOffsetY = (random.nextDouble() - 0.5) * 2.0 * shakeIntensity;
            shakeIntensity = Math.max(0, shakeIntensity - deltaTime * 35.0);
        } else {
            shakeOffsetX = 0.0;
            shakeOffsetY = 0.0;
            shakeIntensity = 0.0;
        }

        // Clamp camera to map bounds
        double halfW = viewportWidth / 2.0;
        double halfH = viewportHeight / 2.0;
        this.x = Math.max(halfW, Math.min(mapWidth - halfW, this.x));
        this.y = Math.max(halfH, Math.min(mapHeight - halfH, this.y));
    }

    public void addShake(double intensity) {
        this.shakeIntensity = Math.min(25.0, this.shakeIntensity + intensity);
    }

    public double getRenderOriginX() {
        return x - (viewportWidth / 2.0) + shakeOffsetX;
    }

    public double getRenderOriginY() {
        return y - (viewportHeight / 2.0) + shakeOffsetY;
    }

    public Point2D screenToWorld(double screenX, double screenY) {
        return new Point2D(getRenderOriginX() + screenX, getRenderOriginY() + screenY);
    }

    public void resize(double w, double h) {
        this.viewportWidth = w;
        this.viewportHeight = h;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getViewportWidth() { return viewportWidth; }
    public double getViewportHeight() { return viewportHeight; }
}

