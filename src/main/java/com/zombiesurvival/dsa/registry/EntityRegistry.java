package com.zombiesurvival.dsa.registry;

import com.zombiesurvival.entities.*;

import java.util.*;

/**
 * HashMap Registry:
 * Stores and manages dynamic entities (Zombies, Projectiles, Pickups) with O(1) key-value access.
 * Tracks game stats and kill tallies via internal HashMaps.
 */
public class EntityRegistry {

    // O(1) Entity Lookups
    private final Map<Long, Zombie> zombiesMap;
    private final Map<Long, Bullet> bulletsMap;
    private final List<LootCrate> lootCrates;
    private final List<ExplosiveBarrel> barrels;
    private final List<BloodDecal> bloodDecals;

    // Statistics HashMap
    private final Map<String, Integer> killStatistics;
    private final Map<String, Object> globalMetadata;

    public EntityRegistry() {
        this.zombiesMap = new HashMap<>();
        this.bulletsMap = new HashMap<>();
        this.lootCrates = new ArrayList<>();
        this.barrels = new ArrayList<>();
        this.bloodDecals = new ArrayList<>();
        this.killStatistics = new HashMap<>();
        this.globalMetadata = new HashMap<>();

        // Initialize kill stats for all zombie types
        for (ZombieType type : ZombieType.values()) {
            killStatistics.put(type.name(), 0);
        }
    }

    public void addZombie(Zombie zombie) {
        if (zombie != null) {
            zombiesMap.put(zombie.getId(), zombie);
        }
    }

    public Zombie getZombie(long id) {
        return zombiesMap.get(id); // O(1) HashMap lookup
    }

    public void removeZombie(long id) {
        zombiesMap.remove(id); // O(1) HashMap removal
    }

    public void addBullet(Bullet bullet) {
        if (bullet != null) {
            bulletsMap.put(bullet.getId(), bullet);
        }
    }

    public void recordKill(ZombieType type) {
        String key = type.name();
        killStatistics.put(key, killStatistics.getOrDefault(key, 0) + 1);
    }

    public int getKillsForType(ZombieType type) {
        return killStatistics.getOrDefault(type.name(), 0);
    }

    public void addBloodDecal(BloodDecal decal) {
        if (bloodDecals.size() > 220) {
            bloodDecals.remove(0); // Cap memory/render overhead
        }
        bloodDecals.add(decal);
    }

    public void addLootCrate(LootCrate crate) {
        lootCrates.add(crate);
    }

    public void addBarrel(ExplosiveBarrel barrel) {
        barrels.add(barrel);
    }

    public Collection<Zombie> getZombies() { return zombiesMap.values(); }
    public List<Zombie> getZombieList() { return new ArrayList<>(zombiesMap.values()); }
    public Collection<Bullet> getBullets() { return bulletsMap.values(); }
    public List<LootCrate> getLootCrates() { return lootCrates; }
    public List<ExplosiveBarrel> getBarrels() { return barrels; }
    public List<BloodDecal> getBloodDecals() { return bloodDecals; }
    public Map<String, Integer> getKillStatistics() { return killStatistics; }
    public Map<String, Object> getGlobalMetadata() { return globalMetadata; }

    public int getActiveZombieCount() { return zombiesMap.size(); }
    public int getActiveBulletCount() { return bulletsMap.size(); }
}

