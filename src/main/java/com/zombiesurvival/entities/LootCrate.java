package com.zombiesurvival.entities;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class LootCrate extends Entity {
    public enum LootType {
        MEDKIT(Color.web("#22c55e"), "MEDKIT"),
        ARMOR(Color.web("#38bdf8"), "ARMOR VEST"),
        AMMO(Color.web("#f59e0b"), "AMMO CRATE");

        private final Color color;
        private final String label;
        LootType(Color color, String label) { this.color = color; this.label = label; }
        public Color getColor() { return color; }
        public String getLabel() { return label; }
    }

    private final LootType lootType;
    private double bobTimer;

    public LootCrate(double x, double y, LootType lootType) {
        super(x, y, 14.0, 1.0);
        this.lootType = lootType;
        this.bobTimer = Math.random() * 5.0;
    }

    @Override
    public void update(double deltaTime) {
        bobTimer += deltaTime * 3.5;
    }

    @Override
    public void render(GraphicsContext gc) {
        gc.save();
        gc.translate(x, y);

        double pulse = Math.sin(bobTimer) * 2.0;

        // Glowing aura
        gc.setFill(Color.color(lootType.getColor().getRed(), lootType.getColor().getGreen(), lootType.getColor().getBlue(), 0.22));
        gc.fillOval(-radius - 5 + pulse, -radius - 5 + pulse, (radius + 5 - pulse) * 2, (radius + 5 - pulse) * 2);

        // Box container
        gc.setFill(Color.web("#1e242b"));
        gc.fillRoundRect(-radius, -radius, radius * 2, radius * 2, 6, 6);

        gc.setStroke(lootType.getColor());
        gc.setLineWidth(2.0);
        gc.strokeRoundRect(-radius, -radius, radius * 2, radius * 2, 6, 6);

        // Icon inside
        gc.setFill(lootType.getColor());
        switch (lootType) {
            case MEDKIT -> {
                // Cross
                gc.fillRect(-2, -6, 4, 12);
                gc.fillRect(-6, -2, 12, 4);
            }
            case ARMOR -> {
                // Shield polygon
                gc.fillPolygon(new double[]{-5, 5, 5, 0, -5}, new double[]{-5, -5, 2, 6, 2}, 5);
            }
            case AMMO -> {
                // Bullet icons
                gc.fillRect(-4, -5, 3, 10);
                gc.fillRect(1, -5, 3, 10);
            }
        }

        gc.restore();
    }

    public LootType getLootType() { return lootType; }
}

