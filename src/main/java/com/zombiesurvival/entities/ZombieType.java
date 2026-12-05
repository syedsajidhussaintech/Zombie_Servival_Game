package com.zombiesurvival.entities;

import javafx.scene.paint.Color;

public enum ZombieType {
    WALKER(100, 75.0, 15.0, 22.0, 150, Color.web("#4b7050"), "Walker"),
    RUNNER(65, 165.0, 20.0, 19.0, 400, Color.web("#943838"), "Runner"),
    BRUTE(380, 52.0, 45.0, 32.0, 600, Color.web("#38485c"), "Armored Brute"),
    SPITTER(85, 95.0, 25.0, 20.0, 450, Color.web("#3d8234"), "Acid Spitter"),
    BOSS(1200, 105.0, 55.0, 42.0, 1000, Color.web("#751818"), "NEMESIS BOSS");

    private final double maxHealth;
    private final double baseSpeed;
    private final double attackDamage;
    private final double radius;
    private final int baseThreatScore;
    private final Color primaryColor;
    private final String displayName;

    ZombieType(double maxHealth, double baseSpeed, double attackDamage, double radius,
               int baseThreatScore, Color primaryColor, String displayName) {
        this.maxHealth = maxHealth;
        this.baseSpeed = baseSpeed;
        this.attackDamage = attackDamage;
        this.radius = radius;
        this.baseThreatScore = baseThreatScore;
        this.primaryColor = primaryColor;
        this.displayName = displayName;
    }

    public double getMaxHealth() { return maxHealth; }
    public double getBaseSpeed() { return baseSpeed; }
    public double getAttackDamage() { return attackDamage; }
    public double getRadius() { return radius; }
    public int getBaseThreatScore() { return baseThreatScore; }
    public Color getPrimaryColor() { return primaryColor; }
    public String getDisplayName() { return displayName; }
}

