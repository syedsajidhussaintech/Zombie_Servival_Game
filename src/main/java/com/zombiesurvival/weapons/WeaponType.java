package com.zombiesurvival.weapons;

public enum WeaponType {
    PISTOL("Glock-19", 28.0, 0.22, 12, 12, 1.2, 580.0, 0.05, 1, 10, "9mm Tactical Pistol"),
    SHOTGUN("M870 Tactical", 16.0, 0.75, 8, 8, 2.2, 520.0, 0.22, 7, 25, "Pump Action Shotgun (7 pellets)"),
    ASSAULT_RIFLE("M4A1 Carbine", 34.0, 0.09, 30, 30, 1.8, 700.0, 0.07, 1, 18, "Full-Auto Assault Rifle"),
    GRENADE_LAUNCHER("M79 Thumper", 220.0, 1.4, 1, 1, 2.5, 420.0, 0.02, 1, 35, "High-Explosive 40mm Launcher");

    private final String name;
    private final double damage;
    private final double fireRate; // Seconds between shots
    private final int clipSize;
    private final int maxClip;
    private final double reloadTime; // Seconds
    private final double bulletSpeed;
    private final double bulletSpread; // Radians spread
    private final int pelletsPerShot;
    private final int soundRadiusTiles; // Gunshot acoustic radius for BFS propagation
    private final String description;

    WeaponType(String name, double damage, double fireRate, int clipSize, int maxClip,
               double reloadTime, double bulletSpeed, double bulletSpread, int pelletsPerShot,
               int soundRadiusTiles, String description) {
        this.name = name;
        this.damage = damage;
        this.fireRate = fireRate;
        this.clipSize = clipSize;
        this.maxClip = maxClip;
        this.reloadTime = reloadTime;
        this.bulletSpeed = bulletSpeed;
        this.bulletSpread = bulletSpread;
        this.pelletsPerShot = pelletsPerShot;
        this.soundRadiusTiles = soundRadiusTiles;
        this.description = description;
    }

    public String getName() { return name; }
    public double getDamage() { return damage; }
    public double getFireRate() { return fireRate; }
    public int getClipSize() { return clipSize; }
    public int getMaxClip() { return maxClip; }
    public double getReloadTime() { return reloadTime; }
    public double getBulletSpeed() { return bulletSpeed; }
    public double getBulletSpread() { return bulletSpread; }
    public int getPelletsPerShot() { return pelletsPerShot; }
    public int getSoundRadiusTiles() { return soundRadiusTiles; }
    public String getDescription() { return description; }
}

