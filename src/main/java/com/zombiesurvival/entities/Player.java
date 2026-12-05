package com.zombiesurvival.entities;

import com.zombiesurvival.weapons.Weapon;
import com.zombiesurvival.weapons.WeaponType;
import javafx.geometry.Point2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.paint.CycleMethod;

import java.util.ArrayList;
import java.util.List;

/**
 * Tactical Survivor Player entity.
 * Supports WASD tactical movement, sprinting, dash-roll, multi-weapon switching,
 * dynamic flashlight, laser sight, and stamina management.
 */
public class Player extends Entity {
    private double armor;
    private double maxArmor;
    private double stamina;
    private double maxStamina;
    private boolean sprinting;
    private double dashCooldown;
    private double dashTimer;
    private boolean isDashing;

    private final List<Weapon> inventory;
    private int activeWeaponIndex;

    // Flashlight & Laser Sight
    private boolean flashlightEnabled = true;
    private boolean laserSightEnabled = true;
    private double flashlightRange = 520.0;
    private double flashlightSpread = Math.toRadians(62.0);

    // Muzzle flash recoil visual timer
    private double muzzleFlashTimer = 0.0;
    private double recoilOffset = 0.0;

    // Scoring & Statistics
    private int score = 0;
    private int kills = 0;
    private int shotsFired = 0;
    private int shotsHit = 0;
    private int killCombo = 0;
    private double comboTimer = 0.0;

    public Player(double x, double y) {
        super(x, y, 18.0, 100.0);
        this.maxArmor = 100.0;
        this.armor = 50.0;
        this.maxStamina = 100.0;
        this.stamina = 100.0;
        this.dashCooldown = 0.0;
        this.dashTimer = 0.0;
        this.isDashing = false;

        this.inventory = new ArrayList<>();
        this.inventory.add(new Weapon(WeaponType.PISTOL, 60));
        this.inventory.add(new Weapon(WeaponType.SHOTGUN, 32));
        this.inventory.add(new Weapon(WeaponType.ASSAULT_RIFLE, 180));
        this.inventory.add(new Weapon(WeaponType.GRENADE_LAUNCHER, 8));
        this.activeWeaponIndex = 0;
    }

    @Override
    public void update(double deltaTime) {
        // Update active weapon
        Weapon currentWeapon = getActiveWeapon();
        if (currentWeapon != null) {
            currentWeapon.update(deltaTime);
        }

        // Muzzle flash decay
        if (muzzleFlashTimer > 0) {
            muzzleFlashTimer -= deltaTime;
        }
        if (recoilOffset > 0) {
            recoilOffset = Math.max(0, recoilOffset - deltaTime * 35.0);
        }

        // Dash handling
        if (dashCooldown > 0) {
            dashCooldown -= deltaTime;
        }
        if (isDashing) {
            dashTimer -= deltaTime;
            if (dashTimer <= 0) {
                isDashing = false;
            }
        }

        // Stamina logic: sprint consumption or regeneration
        if (sprinting && (vx != 0 || vy != 0)) {
            stamina -= deltaTime * 30.0;
            if (stamina <= 0) {
                stamina = 0;
                sprinting = false;
            }
        } else {
            if (stamina < maxStamina) {
                stamina = Math.min(maxStamina, stamina + deltaTime * 22.0);
            }
        }

        // Combo timer decay
        if (comboTimer > 0) {
            comboTimer -= deltaTime;
            if (comboTimer <= 0) {
                killCombo = 0;
            }
        }

        // Apply movement velocity
        x += vx * deltaTime;
        y += vy * deltaTime;
    }

    public void triggerDash(double moveX, double moveY) {
        if (dashCooldown <= 0 && stamina >= 25.0) {
            stamina -= 25.0;
            isDashing = true;
            dashTimer = 0.22;
            dashCooldown = 0.9;

            double len = Math.hypot(moveX, moveY);
            if (len > 0.01) {
                vx = (moveX / len) * 580.0;
                vy = (moveY / len) * 580.0;
            } else {
                vx = Math.cos(angle) * 580.0;
                vy = Math.sin(angle) * 580.0;
            }
        }
    }

    public void triggerMuzzleFlash() {
        this.muzzleFlashTimer = 0.07;
        this.recoilOffset = 5.0;
        this.shotsFired++;
    }

    public void recordHit() {
        this.shotsHit++;
    }

    public void recordKill(ZombieType type) {
        kills++;
        killCombo++;
        comboTimer = 3.5;
        int multiplier = Math.min(5, 1 + killCombo / 3);
        score += type.getBaseThreatScore() * multiplier;
    }

    @Override
    public void takeDamage(double amount) {
        if (isDashing) return; // Invulnerability frames during tactical roll

        // Armor absorbs 65% of damage first
        if (armor > 0) {
            double armorAbsorb = amount * 0.65;
            double healthDamage = amount * 0.35;

            if (armor >= armorAbsorb) {
                armor -= armorAbsorb;
                super.takeDamage(healthDamage);
            } else {
                double remainder = armorAbsorb - armor;
                armor = 0;
                super.takeDamage(healthDamage + remainder);
            }
        } else {
            super.takeDamage(amount);
        }
    }

    public void heal(double amount) {
        health = Math.min(maxHealth, health + amount);
    }

    public void restoreArmor(double amount) {
        armor = Math.min(maxArmor, armor + amount);
    }

    public void switchWeapon(int index) {
        if (index >= 0 && index < inventory.size()) {
            activeWeaponIndex = index;
        }
    }

    public void nextWeapon() {
        activeWeaponIndex = (activeWeaponIndex + 1) % inventory.size();
    }

    public void prevWeapon() {
        activeWeaponIndex = (activeWeaponIndex - 1 + inventory.size()) % inventory.size();
    }

    public Weapon getActiveWeapon() {
        if (activeWeaponIndex >= 0 && activeWeaponIndex < inventory.size()) {
            return inventory.get(activeWeaponIndex);
        }
        return null;
    }

    @Override
    public void render(GraphicsContext gc) {
        gc.save();
        gc.translate(x, y);

        // Flashlight Cone (rendered in world space if enabled)
        if (flashlightEnabled) {
            renderFlashlight(gc);
        }

        // Rotate for player body and arms towards aiming angle
        gc.rotate(Math.toDegrees(angle));

        // Recoil offset pushes player back slightly
        double drawX = -recoilOffset;

        // Tactical Shadow under player
        gc.setFill(Color.color(0, 0, 0, 0.45));
        gc.fillOval(-radius - 3, -radius - 1, (radius + 3) * 2, (radius + 1) * 2);

        // Hands & Weapon
        renderWeaponHands(gc, drawX);

        // Survivor Body (Tactical Vest & Helmet)
        // Shoulders / Arms
        gc.setFill(Color.web("#2c382e")); // Military olive drab
        gc.fillOval(-radius + 2 + drawX, -radius - 2, radius * 2 - 4, (radius + 2) * 2);

        // Tactical Armor Vest (Dark slate)
        gc.setFill(Color.web("#1e2420"));
        gc.fillRoundRect(-radius + 4 + drawX, -radius + 4, radius * 2 - 8, radius * 2 - 8, 6, 6);

        // Pouches on vest
        gc.setFill(Color.web("#3b473a"));
        gc.fillRect(-radius + 7 + drawX, -radius + 6, 4, 6);
        gc.fillRect(-radius + 13 + drawX, -radius + 6, 4, 6);

        // Helmet / Head
        gc.setFill(Color.web("#3d4a3b"));
        gc.fillOval(-radius + 6 + drawX, -radius + 6, 16, 16);

        // Goggles / Visor highlight
        gc.setFill(Color.web("#38bdf8", 0.85)); // Tactical cyan visor glint
        gc.fillRect(drawX + 4, -3, 3, 6);

        // Muzzle Flash
        if (muzzleFlashTimer > 0) {
            renderMuzzleFlash(gc, drawX);
        }

        gc.restore();

        // Laser Sight (World Coordinates)
        if (laserSightEnabled) {
            renderLaserSight(gc);
        }
    }

    private void renderFlashlight(GraphicsContext gc) {
        gc.save();
        double startAngleDeg = Math.toDegrees(angle - flashlightSpread / 2);
        double extentDeg = Math.toDegrees(flashlightSpread);

        // Soft outer ambient glow
        RadialGradient flashlightGlow = new RadialGradient(
                0, 0, 0, 0, flashlightRange, false, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.color(1.0, 0.98, 0.85, 0.28)),
                new Stop(0.65, Color.color(1.0, 0.95, 0.75, 0.12)),
                new Stop(1.0, Color.color(1.0, 0.9, 0.6, 0.0))
        );
        gc.setFill(flashlightGlow);
        gc.fillArc(-flashlightRange, -flashlightRange, flashlightRange * 2, flashlightRange * 2,
                -startAngleDeg - extentDeg, extentDeg, javafx.scene.shape.ArcType.ROUND);

        // Bright central spotlight core
        RadialGradient coreBeam = new RadialGradient(
                0, 0, 0, 0, flashlightRange * 0.75, false, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.color(1.0, 1.0, 0.95, 0.40)),
                new Stop(0.4, Color.color(1.0, 0.98, 0.88, 0.18)),
                new Stop(1.0, Color.color(1.0, 0.9, 0.7, 0.0))
        );
        gc.setFill(coreBeam);
        gc.fillArc(-flashlightRange * 0.75, -flashlightRange * 0.75,
                flashlightRange * 1.5, flashlightRange * 1.5,
                -Math.toDegrees(angle - flashlightSpread * 0.3) - Math.toDegrees(flashlightSpread * 0.6),
                Math.toDegrees(flashlightSpread * 0.6), javafx.scene.shape.ArcType.ROUND);

        gc.restore();
    }

    private void renderWeaponHands(GraphicsContext gc, double drawX) {
        Weapon current = getActiveWeapon();
        if (current == null) return;

        double barrelLen = switch (current.getType()) {
            case PISTOL -> 18.0;
            case SHOTGUN -> 28.0;
            case ASSAULT_RIFLE -> 26.0;
            case GRENADE_LAUNCHER -> 22.0;
        };

        // Arms holding firearm
        gc.setFill(Color.web("#d1a884")); // Skin tone for hands
        gc.fillOval(drawX + 8, -10, 6, 6);
        gc.fillOval(drawX + 16, -5, 6, 6);

        // Gun barrel / receiver
        gc.setFill(Color.web("#14171a")); // Gun metal black
        gc.fillRect(drawX + 8, -4, barrelLen, 6);

        // Metallic receiver detail
        gc.setFill(Color.web("#38404a"));
        gc.fillRect(drawX + 10, -3, barrelLen * 0.6, 4);

        if (current.getType() == WeaponType.SHOTGUN) {
            // Wood pump
            gc.setFill(Color.web("#8b5a2b"));
            gc.fillRect(drawX + 14, -3, 8, 4);
        } else if (current.getType() == WeaponType.ASSAULT_RIFLE) {
            // Magazine
            gc.setFill(Color.web("#0d0f12"));
            gc.fillRect(drawX + 12, 1, 6, 5);
        }
    }

    private void renderMuzzleFlash(GraphicsContext gc, double drawX) {
        double muzzleX = drawX + 32.0;
        double muzzleY = -1.0;

        // Multi-point bright star flash
        gc.setFill(Color.web("#fff3a8"));
        gc.fillOval(muzzleX - 4, muzzleY - 8, 18, 16);

        gc.setFill(Color.web("#ff9d24", 0.9));
        gc.fillPolygon(
                new double[]{muzzleX, muzzleX + 22, muzzleX + 7, muzzleX + 26, muzzleX + 7, muzzleX + 18},
                new double[]{muzzleY - 10, muzzleY - 6, muzzleY - 2, muzzleY, muzzleY + 4, muzzleY + 9},
                6
        );
    }

    private void renderLaserSight(GraphicsContext gc) {
        // Red tactical laser line extending from gun tip
        double gunTipX = x + Math.cos(angle) * 26.0 - Math.sin(angle) * 2.0;
        double gunTipY = y + Math.sin(angle) * 26.0 + Math.cos(angle) * 2.0;

        double targetX = gunTipX + Math.cos(angle) * 600.0;
        double targetY = gunTipY + Math.sin(angle) * 600.0;

        gc.setStroke(Color.color(1.0, 0.08, 0.08, 0.35));
        gc.setLineWidth(1.0);
        gc.strokeLine(gunTipX, gunTipY, targetX, targetY);

        // Core bright beam
        gc.setStroke(Color.color(1.0, 0.5, 0.5, 0.65));
        gc.setLineWidth(0.5);
        gc.strokeLine(gunTipX, gunTipY, targetX, targetY);

        // Aiming dot
        gc.setFill(Color.color(1.0, 0.1, 0.1, 0.85));
        gc.fillOval(targetX - 2.5, targetY - 2.5, 5, 5);
    }

    public double getArmor() { return armor; }
    public double getMaxArmor() { return maxArmor; }
    public double getStamina() { return stamina; }
    public double getMaxStamina() { return maxStamina; }
    public boolean isSprinting() { return sprinting; }
    public void setSprinting(boolean sprinting) { this.sprinting = sprinting; }
    public boolean isDashing() { return isDashing; }
    public boolean isFlashlightEnabled() { return flashlightEnabled; }
    public void toggleFlashlight() { this.flashlightEnabled = !this.flashlightEnabled; }
    public boolean isLaserSightEnabled() { return laserSightEnabled; }
    public void toggleLaserSight() { this.laserSightEnabled = !this.laserSightEnabled; }
    public int getScore() { return score; }
    public int getKills() { return kills; }
    public int getShotsFired() { return shotsFired; }
    public int getShotsHit() { return shotsHit; }
    public int getKillCombo() { return killCombo; }
    public double getAccuracy() {
        if (shotsFired == 0) return 100.0;
        return (double) shotsHit / shotsFired * 100.0;
    }
    public List<Weapon> getInventory() { return inventory; }
    public int getActiveWeaponIndex() { return activeWeaponIndex; }
}

