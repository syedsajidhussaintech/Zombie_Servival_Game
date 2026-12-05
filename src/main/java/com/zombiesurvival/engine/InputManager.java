package com.zombiesurvival.engine;

import javafx.geometry.Point2D;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;

import java.util.HashSet;
import java.util.Set;

/**
 * Handles all user keyboard and mouse input events.
 */
public class InputManager {
    private final Set<KeyCode> activeKeys = new HashSet<>();
    private double mouseScreenX = 0;
    private double mouseScreenY = 0;
    private boolean mousePrimaryDown = false;
    private boolean mouseSecondaryDown = false;

    // Single trigger actions
    private boolean reloadRequested = false;
    private boolean dashRequested = false;
    private boolean debugToggleRequested = false;
    private boolean helpToggleRequested = false;
    private boolean pauseToggleRequested = false;
    private boolean flashlightToggleRequested = false;
    private boolean laserToggleRequested = false;
    private int weaponSlotRequested = -1;

    public void attach(Scene scene) {
        scene.setOnKeyPressed(event -> {
            KeyCode code = event.getCode();
            activeKeys.add(code);

            if (code == KeyCode.R) reloadRequested = true;
            if (code == KeyCode.SPACE) dashRequested = true;
            if (code == KeyCode.F3) debugToggleRequested = true;
            if (code == KeyCode.F1 || code == KeyCode.H) helpToggleRequested = true;
            if (code == KeyCode.P || code == KeyCode.ESCAPE) pauseToggleRequested = true;
            if (code == KeyCode.F) flashlightToggleRequested = true;
            if (code == KeyCode.L) laserToggleRequested = true;

            if (code == KeyCode.DIGIT1) weaponSlotRequested = 0;
            if (code == KeyCode.DIGIT2) weaponSlotRequested = 1;
            if (code == KeyCode.DIGIT3) weaponSlotRequested = 2;
            if (code == KeyCode.DIGIT4) weaponSlotRequested = 3;
        });

        scene.setOnKeyReleased(event -> activeKeys.remove(event.getCode()));

        scene.setOnMouseMoved(event -> {
            mouseScreenX = event.getX();
            mouseScreenY = event.getY();
        });

        scene.setOnMouseDragged(event -> {
            mouseScreenX = event.getX();
            mouseScreenY = event.getY();
        });

        scene.setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.PRIMARY) mousePrimaryDown = true;
            if (event.getButton() == MouseButton.SECONDARY) mouseSecondaryDown = true;
        });

        scene.setOnMouseReleased(event -> {
            if (event.getButton() == MouseButton.PRIMARY) mousePrimaryDown = false;
            if (event.getButton() == MouseButton.SECONDARY) mouseSecondaryDown = false;
        });
    }

    public Point2D getMovementVector() {
        double dx = 0;
        double dy = 0;

        if (activeKeys.contains(KeyCode.W) || activeKeys.contains(KeyCode.UP)) dy -= 1;
        if (activeKeys.contains(KeyCode.S) || activeKeys.contains(KeyCode.DOWN)) dy += 1;
        if (activeKeys.contains(KeyCode.A) || activeKeys.contains(KeyCode.LEFT)) dx -= 1;
        if (activeKeys.contains(KeyCode.D) || activeKeys.contains(KeyCode.RIGHT)) dx += 1;

        // Diagonal normalization
        double length = Math.hypot(dx, dy);
        if (length > 0) {
            return new Point2D(dx / length, dy / length);
        }
        return new Point2D(0, 0);
    }

    public boolean isSprinting() {
        return activeKeys.contains(KeyCode.SHIFT);
    }

    public boolean isShooting() {
        return mousePrimaryDown;
    }

    public boolean isAiming() {
        return mouseSecondaryDown;
    }

    public boolean consumeReload() {
        if (reloadRequested) {
            reloadRequested = false;
            return true;
        }
        return false;
    }

    public boolean consumeDash() {
        if (dashRequested) {
            dashRequested = false;
            return true;
        }
        return false;
    }

    public boolean consumeDebugToggle() {
        if (debugToggleRequested) {
            debugToggleRequested = false;
            return true;
        }
        return false;
    }

    public boolean consumeHelpToggle() {
        if (helpToggleRequested) {
            helpToggleRequested = false;
            return true;
        }
        return false;
    }

    public boolean consumePauseToggle() {
        if (pauseToggleRequested) {
            pauseToggleRequested = false;
            return true;
        }
        return false;
    }

    public boolean consumeFlashlightToggle() {
        if (flashlightToggleRequested) {
            flashlightToggleRequested = false;
            return true;
        }
        return false;
    }

    public boolean consumeLaserToggle() {
        if (laserToggleRequested) {
            laserToggleRequested = false;
            return true;
        }
        return false;
    }

    public int consumeWeaponSlot() {
        int slot = weaponSlotRequested;
        weaponSlotRequested = -1;
        return slot;
    }

    public double getMouseScreenX() { return mouseScreenX; }
    public double getMouseScreenY() { return mouseScreenY; }
}

