package com.zombiesurvival.entities;

import javafx.geometry.Point2D;
import javafx.scene.canvas.GraphicsContext;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Base abstract class for all dynamic interactive entities in the game.
 */
public abstract class Entity {
    private static final AtomicLong ID_GENERATOR = new AtomicLong(1);

    protected final long id;
    protected double x;
    protected double y;
    protected double vx;
    protected double vy;
    protected double angle; // In radians
    protected double radius;
    protected double health;
    protected double maxHealth;
    protected boolean alive;

    public Entity(double x, double y, double radius, double maxHealth) {
        this.id = ID_GENERATOR.getAndIncrement();
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.alive = true;
        this.angle = 0.0;
    }

    public abstract void update(double deltaTime);
    public abstract void render(GraphicsContext gc);

    public void takeDamage(double amount) {
        if (!alive) return;
        health -= amount;
        if (health <= 0) {
            health = 0;
            alive = false;
            onDeath();
        }
    }

    protected void onDeath() {}

    public double distanceTo(Entity other) {
        return Math.hypot(this.x - other.x, this.y - other.y);
    }

    public double distanceTo(double targetX, double targetY) {
        return Math.hypot(this.x - targetX, this.y - targetY);
    }

    public double angleTo(double targetX, double targetY) {
        return Math.atan2(targetY - this.y, targetX - this.x);
    }

    public Point2D getPosition() { return new Point2D(x, y); }
    public long getId() { return id; }
    public double getX() { return x; }
    public void setX(double x) { this.x = x; }
    public double getY() { return y; }
    public void setY(double y) { this.y = y; }
    public double getVx() { return vx; }
    public void setVx(double vx) { this.vx = vx; }
    public double getVy() { return vy; }
    public void setVy(double vy) { this.vy = vy; }
    public double getAngle() { return angle; }
    public void setAngle(double angle) { this.angle = angle; }
    public double getRadius() { return radius; }
    public void setRadius(double radius) { this.radius = radius; }
    public double getHealth() { return health; }
    public void setHealth(double health) { this.health = health; }
    public double getMaxHealth() { return maxHealth; }
    public boolean isAlive() { return alive; }
    public void setAlive(boolean alive) { this.alive = alive; }
}

