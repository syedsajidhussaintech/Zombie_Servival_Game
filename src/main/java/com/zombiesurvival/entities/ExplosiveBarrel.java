package com.zombiesurvival.entities;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class ExplosiveBarrel extends Entity {
    private boolean ignited;
    private double igniteTimer;
    private double blastRadius = 180.0;
    private double blastDamage = 260.0;

    public ExplosiveBarrel(double x, double y) {
        super(x, y, 16.0, 30.0);
        this.ignited = false;
        this.igniteTimer = 0.0;
    }

    @Override
    public void update(double deltaTime) {
        if (ignited) {
            igniteTimer -= deltaTime;
            if (igniteTimer <= 0) {
                alive = false; // Detonate
            }
        }
    }

    @Override
    public void takeDamage(double amount) {
        super.takeDamage(amount);
        if (!alive && !ignited) {
            // Instant trigger on death
            ignited = true;
            igniteTimer = 0.0;
        } else if (!ignited) {
            ignited = true;
            igniteTimer = 0.35; // Short fuse
        }
    }

    @Override
    public void render(GraphicsContext gc) {
        gc.save();
        gc.translate(x, y);

        // Shadow
        gc.setFill(Color.color(0, 0, 0, 0.45));
        gc.fillOval(-radius - 2, -radius - 1, (radius + 2) * 2, (radius + 1) * 2);

        // Barrel cylinder (Red Biohazard / Fuel)
        Color barrelCol = ignited ? (Math.sin(System.currentTimeMillis() * 0.03) > 0 ? Color.YELLOW : Color.RED) : Color.web("#b91c1c");
        gc.setFill(barrelCol);
        gc.fillOval(-radius, -radius, radius * 2, radius * 2);

        // Metal reinforcement bands
        gc.setStroke(Color.web("#1e293b"));
        gc.setLineWidth(2.0);
        gc.strokeOval(-radius, -radius, radius * 2, radius * 2);
        gc.strokeOval(-radius + 4, -radius + 4, radius * 2 - 8, radius * 2 - 8);

        // Flammable flame hazard icon in center
        gc.setFill(Color.web("#f59e0b"));
        gc.fillPolygon(new double[]{0, 4, 2, 5, 0, -4, -2, -5}, new double[]{-7, -2, 0, 5, 7, 5, 0, -2}, 8);

        gc.restore();
    }

    public double getBlastRadius() { return blastRadius; }
    public double getBlastDamage() { return blastDamage; }
}

