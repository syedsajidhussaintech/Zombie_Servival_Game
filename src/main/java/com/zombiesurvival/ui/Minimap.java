package com.zombiesurvival.ui;

import com.zombiesurvival.dsa.graph.GameMap;
import com.zombiesurvival.entities.LootCrate;
import com.zombiesurvival.entities.Player;
import com.zombiesurvival.entities.Zombie;
import com.zombiesurvival.entities.ZombieType;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.Collection;
import java.util.List;

/**
 * Tactical Radar Minimap:
 * Renders an overhead radar display with walls, player position, rotating sweep line,
 * loot crates, and detected zombie blips.
 */
public class Minimap {
    private final double size = 180.0;
    private double radarSweepAngle = 0.0;

    public void update(double deltaTime) {
        radarSweepAngle = (radarSweepAngle + deltaTime * 2.5) % (Math.PI * 2);
    }

    public void render(GraphicsContext gc, double screenW, GameMap map, Player player, Collection<Zombie> zombies, List<LootCrate> crates) {
        double margin = 20.0;
        double mx = screenW - size - margin;
        double my = margin;

        gc.save();

        // Outer radar circular frame
        gc.setFill(Color.web("#0a0f14", 0.88));
        gc.fillOval(mx, my, size, size);

        gc.setStroke(Color.web("#1e3a4c"));
        gc.setLineWidth(2.5);
        gc.strokeOval(mx, my, size, size);

        // Concentric range rings
        gc.setStroke(Color.web("#163242", 0.6));
        gc.setLineWidth(1.0);
        gc.strokeOval(mx + size * 0.2, my + size * 0.2, size * 0.6, size * 0.6);
        gc.strokeOval(mx + size * 0.35, my + size * 0.35, size * 0.3, size * 0.3);

        // Crosshairs
        gc.strokeLine(mx + size / 2.0, my, mx + size / 2.0, my + size);
        gc.strokeLine(mx, my + size / 2.0, mx + size, my + size / 2.0);

        // Scale factors
        double mapW = map.getWorldWidth();
        double mapH = map.getWorldHeight();
        double scale = (size - 16.0) / Math.max(mapW, mapH);
        double offsetX = mx + 8.0;
        double offsetY = my + 8.0;

        // Draw simplified walls
        gc.setFill(Color.web("#2a3642", 0.7));
        for (int x = 0; x < map.getCols(); x += 2) {
            for (int y = 0; y < map.getRows(); y += 2) {
                if (!map.getTile(x, y).isWalkable()) {
                    double rx = offsetX + (x * GameMap.TILE_SIZE * scale);
                    double ry = offsetY + (y * GameMap.TILE_SIZE * scale);
                    gc.fillRect(rx, ry, GameMap.TILE_SIZE * scale * 2, GameMap.TILE_SIZE * scale * 2);
                }
            }
        }

        // Draw Loot Crates
        gc.setFill(Color.web("#f59e0b"));
        for (LootCrate crate : crates) {
            double cx = offsetX + (crate.getX() * scale);
            double cy = offsetY + (crate.getY() * scale);
            gc.fillOval(cx - 2, cy - 2, 4, 4);
        }

        // Draw Zombies
        for (Zombie z : zombies) {
            if (z.isAlive()) {
                double zx = offsetX + (z.getX() * scale);
                double zy = offsetY + (z.getY() * scale);

                if (z.getType() == ZombieType.BOSS) {
                    gc.setFill(Color.web("#ef4444"));
                    gc.fillOval(zx - 4, zy - 4, 8, 8);
                } else if (z.getType() == ZombieType.BRUTE) {
                    gc.setFill(Color.web("#f87171"));
                    gc.fillOval(zx - 3, zy - 3, 6, 6);
                } else {
                    gc.setFill(Color.web("#dc2626", 0.9));
                    gc.fillOval(zx - 2, zy - 2, 4, 4);
                }
            }
        }

        // Draw Player (Tactical Green Blip with heading cone)
        double px = offsetX + (player.getX() * scale);
        double py = offsetY + (player.getY() * scale);

        gc.setFill(Color.web("#22c55e"));
        gc.fillOval(px - 3.5, py - 3.5, 7, 7);

        // Heading tick
        double hx = px + Math.cos(player.getAngle()) * 8.0;
        double hy = py + Math.sin(player.getAngle()) * 8.0;
        gc.setStroke(Color.web("#4ade80"));
        gc.setLineWidth(1.5);
        gc.strokeLine(px, py, hx, hy);

        // Rotating radar sweep line
        double sweepX = mx + size / 2.0 + Math.cos(radarSweepAngle) * (size / 2.0 - 2);
        double sweepY = my + size / 2.0 + Math.sin(radarSweepAngle) * (size / 2.0 - 2);
        gc.setStroke(Color.web("#38bdf8", 0.35));
        gc.setLineWidth(1.5);
        gc.strokeLine(mx + size / 2.0, my + size / 2.0, sweepX, sweepY);

        gc.restore();
    }
}

