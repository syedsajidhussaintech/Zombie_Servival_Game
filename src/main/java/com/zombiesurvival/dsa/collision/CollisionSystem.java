package com.zombiesurvival.dsa.collision;

import com.zombiesurvival.dsa.graph.GameMap;
import com.zombiesurvival.dsa.registry.EntityRegistry;
import com.zombiesurvival.engine.ParticleSystem;
import com.zombiesurvival.engine.SoundSystem;
import com.zombiesurvival.entities.*;
import javafx.geometry.Point2D;

import java.util.*;

/**
 * High-performance Collision Detection System.
 * Uses Spatial Hashing, Circle-Circle, Circle-AABB, and Continuous Segment-Circle Raycasting.
 */
public class CollisionSystem {
    private final SpatialHashGrid<Zombie> zombieSpatialGrid;
    private int checksThisFrame;
    private int collisionsResolvedThisFrame;

    public CollisionSystem() {
        this.zombieSpatialGrid = new SpatialHashGrid<>(128.0);
        this.checksThisFrame = 0;
        this.collisionsResolvedThisFrame = 0;
    }

    public void updateAndResolve(
            Player player,
            EntityRegistry registry,
            GameMap map,
            ParticleSystem particles,
            SoundSystem sounds,
            double deltaTime
    ) {
        checksThisFrame = 0;
        collisionsResolvedThisFrame = 0;

        // 1. Build Spatial Hash Grid for active zombies
        zombieSpatialGrid.clear();
        for (Zombie z : registry.getZombies()) {
            if (z.isAlive()) {
                zombieSpatialGrid.insert(z);
            }
        }

        // 2. Resolve Player vs Map Obstacles (Sliding collision)
        resolveEntityVsMap(player, map);

        // 3. Resolve Zombie vs Map & Zombie vs Zombie Flocking
        List<Zombie> zombies = registry.getZombieList();
        for (int i = 0; i < zombies.size(); i++) {
            Zombie z1 = zombies.get(i);
            if (!z1.isAlive()) continue;

            resolveEntityVsMap(z1, map);

            // Zombie-Zombie separation flocking
            Set<Zombie> neighbors = zombieSpatialGrid.getPotentialCollisions(z1.getX(), z1.getY(), z1.getRadius() * 2.0);
            for (Zombie z2 : neighbors) {
                if (z1 != z2 && z2.isAlive()) {
                    checksThisFrame++;
                    double minDist = z1.getRadius() + z2.getRadius();
                    double dx = z1.getX() - z2.getX();
                    double dy = z1.getY() - z2.getY();
                    double dist = Math.hypot(dx, dy);

                    if (dist < minDist && dist > 0.001) {
                        collisionsResolvedThisFrame++;
                        double overlap = (minDist - dist) * 0.5;
                        double nx = dx / dist;
                        double ny = dy / dist;
                        z1.setX(z1.getX() + nx * overlap);
                        z1.setY(z1.getY() + ny * overlap);
                        z2.setX(z2.getX() - nx * overlap);
                        z2.setY(z2.getY() - ny * overlap);
                    }
                }
            }
        }

        // 4. Resolve Bullets vs Zombies, Barrels, and Walls
        for (Bullet b : registry.getBullets()) {
            if (!b.isAlive()) continue;

            // Bullet vs Map Walls
            int gx = (int) (b.getX() / GameMap.TILE_SIZE);
            int gy = (int) (b.getY() / GameMap.TILE_SIZE);
            if (gx < 0 || gx >= map.getCols() || gy < 0 || gy >= map.getRows() || !map.getTile(gx, gy).isWalkable()) {
                b.setAlive(false);
                particles.spawnSparks(b.getX(), b.getY(), b.getVx(), b.getVy());
                if (b.isExplosive()) {
                    triggerExplosion(b.getX(), b.getY(), 190.0, 240.0, player, registry, particles, sounds);
                }
                continue;
            }

            // Acid Spit vs Player
            if (b.isAcid()) {
                checksThisFrame++;
                if (Hitbox.checkCircleCircle(b.getX(), b.getY(), b.getRadius(), player.getX(), player.getY(), player.getRadius())) {
                    b.setAlive(false);
                    player.takeDamage(b.getDamage());
                    particles.spawnAcidSplatter(b.getX(), b.getY());
                    sounds.playPlayerHurt();
                }
                continue;
            }

            // Bullet vs Explosive Barrels
            for (ExplosiveBarrel barrel : registry.getBarrels()) {
                if (barrel.isAlive()) {
                    checksThisFrame++;
                    if (Hitbox.checkCircleCircle(b.getX(), b.getY(), b.getRadius(), barrel.getX(), barrel.getY(), barrel.getRadius())) {
                        b.setAlive(false);
                        barrel.takeDamage(b.getDamage());
                        particles.spawnSparks(b.getX(), b.getY(), b.getVx(), b.getVy());
                        if (b.isExplosive()) {
                            triggerExplosion(b.getX(), b.getY(), 190.0, 240.0, player, registry, particles, sounds);
                        }
                        break;
                    }
                }
            }
            if (!b.isAlive()) continue;

            // Bullet vs Zombies (Continuous Line Segment vs Circle test)
            Set<Zombie> candidateZombies = zombieSpatialGrid.getPotentialCollisions(b.getX(), b.getY(), 24.0);
            for (Zombie z : candidateZombies) {
                if (!z.isAlive()) continue;

                checksThisFrame++;
                if (Hitbox.checkSegmentCircle(b.getPrevPos(), b.getPosition(), z.getX(), z.getY(), z.getRadius())) {
                    b.setAlive(false);
                    collisionsResolvedThisFrame++;
                    z.takeDamage(b.getDamage());
                    player.recordHit();

                    // Directional blood splatter decal
                    double hitAngle = Math.atan2(b.getVy(), b.getVx());
                    registry.addBloodDecal(new BloodDecal(z.getX(), z.getY(), hitAngle, z.getType() == ZombieType.SPITTER));
                    particles.spawnBloodSplatter(z.getX(), z.getY(), hitAngle, z.getType() == ZombieType.SPITTER);

                    if (!z.isAlive()) {
                        player.recordKill(z.getType());
                        registry.recordKill(z.getType());
                        sounds.playZombieDeath(z.getType());
                        // Chance to drop loot crate
                        if (Math.random() < 0.18) {
                            LootCrate.LootType lt = Math.random() < 0.45 ? LootCrate.LootType.AMMO : (Math.random() < 0.75 ? LootCrate.LootType.MEDKIT : LootCrate.LootType.ARMOR);
                            registry.addLootCrate(new LootCrate(z.getX(), z.getY(), lt));
                        }
                    } else {
                        sounds.playZombieHit();
                    }

                    if (b.isExplosive()) {
                        triggerExplosion(b.getX(), b.getY(), 190.0, 240.0, player, registry, particles, sounds);
                    }
                    break;
                }
            }
        }

        // 5. Check Barrels that just detonated
        for (ExplosiveBarrel barrel : registry.getBarrels()) {
            if (!barrel.isAlive() && barrel.getBlastDamage() > 0) {
                triggerExplosion(barrel.getX(), barrel.getY(), barrel.getBlastRadius(), barrel.getBlastDamage(), player, registry, particles, sounds);
            }
        }

        // 6. Player vs Loot Crates
        Iterator<LootCrate> crateIter = registry.getLootCrates().iterator();
        while (crateIter.hasNext()) {
            LootCrate crate = crateIter.next();
            if (Hitbox.checkCircleCircle(player.getX(), player.getY(), player.getRadius(), crate.getX(), crate.getY(), crate.getRadius())) {
                switch (crate.getLootType()) {
                    case MEDKIT -> player.heal(40.0);
                    case ARMOR -> player.restoreArmor(40.0);
                    case AMMO -> {
                        for (com.zombiesurvival.weapons.Weapon w : player.getInventory()) {
                            w.addReserveAmmo(w.getType().getClipSize() * 2);
                        }
                    }
                }
                sounds.playLootPickup();
                crateIter.remove();
            }
        }
    }

    private void resolveEntityVsMap(Entity entity, GameMap map) {
        double r = entity.getRadius();
        int minGx = Math.max(0, (int) ((entity.getX() - r) / GameMap.TILE_SIZE));
        int maxGx = Math.min(map.getCols() - 1, (int) ((entity.getX() + r) / GameMap.TILE_SIZE));
        int minGy = Math.max(0, (int) ((entity.getY() - r) / GameMap.TILE_SIZE));
        int maxGy = Math.min(map.getRows() - 1, (int) ((entity.getY() + r) / GameMap.TILE_SIZE));

        for (int gx = minGx; gx <= maxGx; gx++) {
            for (int gy = minGy; gy <= maxGy; gy++) {
                if (!map.getTile(gx, gy).isWalkable()) {
                    double tileMinX = gx * GameMap.TILE_SIZE;
                    double tileMinY = gy * GameMap.TILE_SIZE;
                    double tileMaxX = tileMinX + GameMap.TILE_SIZE;
                    double tileMaxY = tileMinY + GameMap.TILE_SIZE;

                    double closestX = Math.max(tileMinX, Math.min(entity.getX(), tileMaxX));
                    double closestY = Math.max(tileMinY, Math.min(entity.getY(), tileMaxY));
                    double dx = entity.getX() - closestX;
                    double dy = entity.getY() - closestY;
                    double distSq = dx * dx + dy * dy;

                    if (distSq < r * r && distSq > 0.0001) {
                        double dist = Math.sqrt(distSq);
                        double overlap = r - dist;
                        entity.setX(entity.getX() + (dx / dist) * overlap);
                        entity.setY(entity.getY() + (dy / dist) * overlap);
                    }
                }
            }
        }
    }

    public void triggerExplosion(
            double ex, double ey, double radius, double damage,
            Player player, EntityRegistry registry,
            ParticleSystem particles, SoundSystem sounds
    ) {
        particles.spawnExplosion(ex, ey, radius);
        sounds.playExplosion();

        // Damage Player if in radius
        double playerDist = player.distanceTo(ex, ey);
        if (playerDist < radius) {
            double falloff = 1.0 - (playerDist / radius);
            player.takeDamage(damage * falloff);
        }

        // Damage all zombies in radius
        for (Zombie z : registry.getZombies()) {
            if (z.isAlive()) {
                double zDist = z.distanceTo(ex, ey);
                if (zDist < radius) {
                    double falloff = 1.0 - (zDist / radius);
                    z.takeDamage(damage * falloff);
                    double angle = Math.atan2(z.getY() - ey, z.getX() - ex);
                    registry.addBloodDecal(new BloodDecal(z.getX(), z.getY(), angle, z.getType() == ZombieType.SPITTER));
                    particles.spawnBloodSplatter(z.getX(), z.getY(), angle, z.getType() == ZombieType.SPITTER);
                    if (!z.isAlive()) {
                        player.recordKill(z.getType());
                        registry.recordKill(z.getType());
                    }
                }
            }
        }
    }

    public int getChecksThisFrame() { return checksThisFrame; }
    public int getCollisionsResolvedThisFrame() { return collisionsResolvedThisFrame; }
}

