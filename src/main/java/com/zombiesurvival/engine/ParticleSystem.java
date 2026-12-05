package com.zombiesurvival.engine;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * High-performance realistic particle effects system.
 * Simulates blood splatters, muzzle flash smoke, ejected brass casings, sparks, and explosion fireballs.
 */
public class ParticleSystem {

    public static class Particle {
        double x, y;
        double vx, vy;
        double radius;
        double life;
        double maxLife;
        Color color;
        boolean isSmoke;
        boolean isBrass;
        double rotation;
        double rotationSpeed;

        public Particle(double x, double y, double vx, double vy, double radius, double maxLife, Color color) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.radius = radius;
            this.maxLife = maxLife;
            this.life = maxLife;
            this.color = color;
            this.isSmoke = false;
            this.isBrass = false;
            this.rotation = 0;
            this.rotationSpeed = 0;
        }
    }

    private final List<Particle> particles = new ArrayList<>(600);
    private final Random random = new Random();

    public void update(double deltaTime) {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.life -= deltaTime;
            if (p.life <= 0) {
                it.remove();
                continue;
            }

            p.x += p.vx * deltaTime;
            p.y += p.vy * deltaTime;

            // Friction / Drag
            p.vx *= (p.isBrass ? 0.90 : (p.isSmoke ? 0.95 : 0.88));
            p.vy *= (p.isBrass ? 0.90 : (p.isSmoke ? 0.95 : 0.88));

            if (p.isBrass) {
                p.rotation += p.rotationSpeed * deltaTime;
            }

            if (p.isSmoke) {
                p.radius += deltaTime * 12.0; // Expanding smoke puff
            }
        }
    }

    public void spawnBloodSplatter(double x, double y, double hitAngle, boolean isToxic) {
        int count = 12 + random.nextInt(10);
        for (int i = 0; i < count; i++) {
            double angle = hitAngle + (random.nextDouble() - 0.5) * 1.4;
            double speed = 80.0 + random.nextDouble() * 260.0;
            double vx = Math.cos(angle) * speed;
            double vy = Math.sin(angle) * speed;
            double r = 2.0 + random.nextDouble() * 3.5;
            double life = 0.35 + random.nextDouble() * 0.45;

            Color c = isToxic
                    ? Color.color(0.2, 0.85, 0.2, 0.8)
                    : Color.color(0.55 + random.nextDouble() * 0.2, 0.02, 0.04, 0.85);

            particles.add(new Particle(x, y, vx, vy, r, life, c));
        }
    }

    public void spawnAcidSplatter(double x, double y) {
        int count = 16;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double speed = 60.0 + random.nextDouble() * 180.0;
            Color c = Color.color(0.25, 0.9, 0.2, 0.85);
            particles.add(new Particle(x, y, Math.cos(angle) * speed, Math.sin(angle) * speed, 3.0, 0.5, c));
        }
    }

    public void spawnSparks(double x, double y, double inVx, double inVy) {
        double hitAngle = Math.atan2(-inVy, -inVx);
        int count = 8;
        for (int i = 0; i < count; i++) {
            double angle = hitAngle + (random.nextDouble() - 0.5) * 1.8;
            double speed = 120.0 + random.nextDouble() * 220.0;
            Color c = (random.nextBoolean()) ? Color.web("#ffe57f") : Color.web("#ff9800");
            particles.add(new Particle(x, y, Math.cos(angle) * speed, Math.sin(angle) * speed, 1.8, 0.18, c));
        }
    }

    public void spawnSmoke(double x, double y) {
        for (int i = 0; i < 3; i++) {
            double vx = (random.nextDouble() - 0.5) * 20.0;
            double vy = (random.nextDouble() - 0.5) * 20.0;
            Particle p = new Particle(x, y, vx, vy, 4.0, 0.45, Color.color(0.4, 0.4, 0.4, 0.35));
            p.isSmoke = true;
            particles.add(p);
        }
    }

    public void spawnShellCasing(double x, double y, double playerAngle) {
        // Eject casing 90 degrees to player right
        double ejectAngle = playerAngle + Math.PI / 2.0 + (random.nextDouble() - 0.5) * 0.4;
        double speed = 90.0 + random.nextDouble() * 70.0;
        Particle p = new Particle(x, y, Math.cos(ejectAngle) * speed, Math.sin(ejectAngle) * speed, 2.0, 1.2, Color.web("#d4af37"));
        p.isBrass = true;
        p.rotation = random.nextDouble() * Math.PI * 2;
        p.rotationSpeed = (random.nextDouble() - 0.5) * 30.0;
        particles.add(p);
    }

    public void spawnExplosion(double x, double y, double blastRadius) {
        // Fireball cluster
        int count = 45;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double speed = 50.0 + random.nextDouble() * (blastRadius * 1.8);
            double r = 8.0 + random.nextDouble() * 16.0;
            double life = 0.5 + random.nextDouble() * 0.5;

            Color c = (i % 3 == 0)
                    ? Color.web("#ff3d00")
                    : ((i % 3 == 1) ? Color.web("#ffb300") : Color.web("#374151"));

            Particle p = new Particle(x, y, Math.cos(angle) * speed, Math.sin(angle) * speed, r, life, c);
            if (i % 3 == 2) p.isSmoke = true;
            particles.add(p);
        }
    }

    public void render(GraphicsContext gc) {
        for (Particle p : particles) {
            double alpha = Math.max(0, p.life / p.maxLife);
            gc.setFill(Color.color(p.color.getRed(), p.color.getGreen(), p.color.getBlue(), alpha * p.color.getOpacity()));

            if (p.isBrass) {
                gc.save();
                gc.translate(p.x, p.y);
                gc.rotate(Math.toDegrees(p.rotation));
                gc.fillRect(-1.5, -3.0, 3.0, 6.0);
                gc.restore();
            } else {
                gc.fillOval(p.x - p.radius, p.y - p.radius, p.radius * 2, p.radius * 2);
            }
        }
    }

    public int getActiveCount() {
        return particles.size();
    }
}

