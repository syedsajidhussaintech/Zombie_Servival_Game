package com.zombiesurvival.weapons;

public class Weapon {
    private final WeaponType type;
    private int ammoInClip;
    private int reserveAmmo;
    private double fireTimer;
    private double reloadTimer;
    private boolean reloading;

    public Weapon(WeaponType type, int initialReserve) {
        this.type = type;
        this.ammoInClip = type.getClipSize();
        this.reserveAmmo = initialReserve;
        this.fireTimer = 0.0;
        this.reloadTimer = 0.0;
        this.reloading = false;
    }

    public void update(double deltaTime) {
        if (fireTimer > 0) {
            fireTimer -= deltaTime;
        }

        if (reloading) {
            reloadTimer -= deltaTime;
            if (reloadTimer <= 0) {
                completeReload();
            }
        }
    }

    public boolean canFire() {
        return !reloading && fireTimer <= 0 && ammoInClip > 0;
    }

    public void fire() {
        if (canFire()) {
            ammoInClip--;
            fireTimer = type.getFireRate();
        }
    }

    public void startReload() {
        if (reloading) return;
        if (ammoInClip >= type.getClipSize()) return; // Already full
        if (reserveAmmo <= 0) return; // No ammo left

        reloading = true;
        reloadTimer = type.getReloadTime();
    }

    private void completeReload() {
        reloading = false;
        int needed = type.getClipSize() - ammoInClip;
        int toAdd = Math.min(needed, reserveAmmo);
        ammoInClip += toAdd;
        reserveAmmo -= toAdd;
    }

    public void addReserveAmmo(int amount) {
        this.reserveAmmo += amount;
    }

    public WeaponType getType() { return type; }
    public int getAmmoInClip() { return ammoInClip; }
    public int getReserveAmmo() { return reserveAmmo; }
    public boolean isReloading() { return reloading; }
    public double getReloadProgress() {
        if (!reloading) return 1.0;
        return 1.0 - (reloadTimer / type.getReloadTime());
    }
}

