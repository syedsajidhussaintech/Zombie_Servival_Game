package com.zombiesurvival.entities;

import javafx.geometry.Point2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * Bullet / Projectile entity.
 * Supports standard bullets, shotgun pellets, grenade launcher explosive shells, and acid spit.
 */
public class Bullet extends Entity {
    private final boolean explosive;
    private final boolean acid;
    private final double damage;
    private double lifetime;
    private double prevX;
    private double prevY;

    public Bullet(double x, double y, double vx, double vy, double damage, boolean explosive, boolean acid, double lifetime) {
        super(x, y, explosive ? 5.0 : (acid ? 6.0 : 3.0), 1.0);
        this.vx = vx;
        this.vy = vy;
        this.damage = damage;
        this.explosive = explosive;
        this.acid = acid;
        this.lifetime = lifetime;
        this.prevX = x;
        this.prevY = y;
        this.angle = Math.atan2(vy, vx);
    }

    @Override
    public void update(double deltaTime) {
        prevX = x;
        prevY = y;
        x += vx * deltaTime;
        y += vy * deltaTime;

        lifetime -= deltaTime;
        if (lifetime <= 0) {
            alive = false;
        }
    }

    @Override
    public void render(GraphicsContext gc) {
        gc.save();

        if (acid) {
            // Glowing toxic acid spit projectile
            gc.setFill(Color.web("#39e639"));
            gc.fillOval(x - radius, y - radius, radius * 2, radius * 2);

            gc.setFill(Color.web("#b8ff52", 0.8));
            gc.fillOval(x - radius * 0.5, y - radius * 0.5, radius, radius);
        } else if (explosive) {
            // 40mm grenade round
            gc.setFill(Color.web("#ff6b00"));
            gc.fillOval(x - radius, y - radius, radius * 2, radius * 2);

            // Smoke trail line
            gc.setStroke(Color.color(0.8, 0.8, 0.8, 0.4));
            gc.setLineWidth(2.5);
            gc.strokeLine(prevX, prevY, x, y);
        } else {
            // High-velocity tracer bullet
            gc.setStroke(Color.web("#ffe57f"));
            gc.setLineWidth(2.0);
            gc.strokeLine(prevX, prevY, x, y);

            // Core bright head
            gc.setFill(Color.WHITE);
            gc.fillOval(x - 2, y - 2, 4, 4);
        }

        gc.restore();
    }

    public boolean isExplosive() { return explosive; }
    public boolean isAcid() { return acid; }
    public double getDamage() { return damage; }
    public Point2D getPrevPos() { return new Point2D(prevX, prevY); }
    public double getPrevX() { return prevX; }
    public double getPrevY() { return prevY; }
}
