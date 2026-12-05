package com.zombiesurvival.ui;

import com.zombiesurvival.dsa.collections.SpawnWaveQueue;
import com.zombiesurvival.dsa.collections.ThreatPriorityQueue;
import com.zombiesurvival.entities.Player;
import com.zombiesurvival.weapons.Weapon;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.paint.CycleMethod;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.List;

/**
 * Tactical Combat HUD:
 * Displays player vitals, active weapons, wave status, kill streaks,
 * and the live Priority Queue threat assessment monitor.
 */
public class HUD {

    private final Font titleFont = Font.font("Consolas", FontWeight.BOLD, 18);
    private final Font largeFont = Font.font("Consolas", FontWeight.BOLD, 28);
    private final Font regularFont = Font.font("Consolas", FontWeight.NORMAL, 14);
    private final Font smallFont = Font.font("Consolas", FontWeight.NORMAL, 11);

    public void render(
            GraphicsContext gc,
            double screenW,
            double screenH,
            Player player,
            SpawnWaveQueue waveQueue,
            ThreatPriorityQueue threatQueue,
            int aliveZombiesCount
    ) {
        gc.save();

        // 1. Top-Left: Player Vitals
        renderVitals(gc, player);

        // 2. Bottom-Left: Weapon Status & Ammo
        renderWeaponStatus(gc, player, screenH);

        // 3. Top-Center: Wave & Tactical Situation
        renderWaveStatus(gc, screenW, waveQueue, player, aliveZombiesCount);

        // 4. Bottom-Right: Priority Queue Threat Analysis
        renderThreatMonitor(gc, screenW, screenH, threatQueue);

        // 5. Bottom Center: Keybind Controls Bar
        renderControlsBar(gc, screenW, screenH);

        gc.restore();
    }

    private void renderVitals(GraphicsContext gc, Player player) {
        double x = 24.0;
        double y = 24.0;
        double barW = 220.0;
        double barH = 14.0;

        // Vitals Container
        gc.setFill(Color.web("#0a0d12", 0.85));
        gc.fillRoundRect(x - 8, y - 8, barW + 16, 84, 8, 8);
        gc.setStroke(Color.web("#1e293b"));
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(x - 8, y - 8, barW + 16, 84, 8, 8);

        // Health Bar
        gc.setFont(smallFont);
        gc.setFill(Color.web("#94a3b8"));
        gc.fillText(String.format("VITALS: %.0f / %.0f", player.getHealth(), player.getMaxHealth()), x, y + 6);

        gc.setFill(Color.web("#1e222a"));
        gc.fillRect(x, y + 10, barW, barH);
        double hpPct = Math.max(0, player.getHealth() / player.getMaxHealth());
        Color hpColor = (hpPct > 0.5) ? Color.web("#22c55e") : (hpPct > 0.25 ? Color.web("#eab308") : Color.web("#ef4444"));
        gc.setFill(hpColor);
        gc.fillRect(x, y + 10, barW * hpPct, barH);

        // Armor Bar
        gc.setFill(Color.web("#94a3b8"));
        gc.fillText(String.format("ARMOR: %.0f / %.0f", player.getArmor(), player.getMaxArmor()), x, y + 36);

        gc.setFill(Color.web("#1e222a"));
        gc.fillRect(x, y + 40, barW, 8);
        double armorPct = Math.max(0, player.getArmor() / player.getMaxArmor());
        gc.setFill(Color.web("#38bdf8"));
        gc.fillRect(x, y + 40, barW * armorPct, 8);

        // Stamina Bar
        gc.setFill(Color.web("#1e222a"));
        gc.fillRect(x, y + 54, barW, 6);
        double stamPct = Math.max(0, player.getStamina() / player.getMaxStamina());
        gc.setFill(Color.web("#facc15"));
        gc.fillRect(x, y + 54, barW * stamPct, 6);
    }

    private void renderWeaponStatus(GraphicsContext gc, Player player, double screenH) {
        double x = 24.0;
        double y = screenH - 120.0;
        Weapon current = player.getActiveWeapon();
        if (current == null) return;

        // Container
        gc.setFill(Color.web("#0a0d12", 0.88));
        gc.fillRoundRect(x - 8, y - 8, 260, 100, 8, 8);
        gc.setStroke(Color.web("#1e293b"));
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(x - 8, y - 8, 260, 100, 8, 8);

        // Weapon Name
        gc.setFont(titleFont);
        gc.setFill(Color.web("#f8fafc"));
        gc.fillText(current.getType().getName(), x, y + 16);

        // Large Ammo Display
        gc.setFont(largeFont);
        if (current.isReloading()) {
            gc.setFill(Color.web("#f59e0b"));
            gc.fillText("RELOADING...", x, y + 48);

            // Reload Bar
            gc.setFill(Color.web("#1e222a"));
            gc.fillRect(x, y + 56, 180, 8);
            gc.setFill(Color.web("#f59e0b"));
            gc.fillRect(x, y + 56, 180 * current.getReloadProgress(), 8);
        } else {
            gc.setFill(Color.web("#38bdf8"));
            gc.fillText(String.format("%02d", current.getAmmoInClip()), x, y + 48);

            gc.setFont(regularFont);
            gc.setFill(Color.web("#94a3b8"));
            gc.fillText(String.format("/ %d", current.getReserveAmmo()), x + 50, y + 48);
        }

        // Weapon Slots Selector (1, 2, 3, 4)
        double slotX = x;
        double slotY = y + 70;
        for (int i = 0; i < player.getInventory().size(); i++) {
            boolean active = (i == player.getActiveWeaponIndex());
            gc.setFill(active ? Color.web("#38bdf8", 0.3) : Color.web("#1e293b", 0.5));
            gc.fillRect(slotX + i * 50, slotY, 44, 18);
            gc.setStroke(active ? Color.web("#38bdf8") : Color.web("#475569"));
            gc.setLineWidth(1.0);
            gc.strokeRect(slotX + i * 50, slotY, 44, 18);

            gc.setFont(smallFont);
            gc.setFill(active ? Color.WHITE : Color.web("#94a3b8"));
            gc.fillText("[" + (i + 1) + "]", slotX + i * 50 + 12, slotY + 13);
        }
    }

    private void renderWaveStatus(GraphicsContext gc, double screenW, SpawnWaveQueue waveQueue, Player player, int aliveZombies) {
        double centerX = screenW / 2.0;
        double y = 24.0;

        gc.setFill(Color.web("#0a0d12", 0.85));
        gc.fillRoundRect(centerX - 160, y - 8, 320, 68, 8, 8);
        gc.setStroke(Color.web("#1e293b"));
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(centerX - 160, y - 8, 320, 68, 8, 8);

        gc.setFont(titleFont);
        if (waveQueue.isInIntermission()) {
            gc.setFill(Color.web("#22c55e"));
            gc.fillText(String.format("INTERMISSION: %.1fs", waveQueue.getWaveIntermissionTimer()), centerX - 100, y + 16);
            gc.setFont(smallFont);
            gc.setFill(Color.web("#94a3b8"));
            gc.fillText("PREPARE DEFENSES & RELOAD", centerX - 75, y + 36);
        } else {
            gc.setFill(Color.web("#ef4444"));
            gc.fillText(String.format("WAVE %02d  |  HOSTILES: %d", waveQueue.getCurrentWave(), aliveZombies), centerX - 130, y + 16);

            gc.setFont(smallFont);
            gc.setFill(Color.web("#94a3b8"));
            gc.fillText(String.format("SPAWN QUEUE REMAINING: %d", waveQueue.getQueueSize()), centerX - 90, y + 36);
        }

        // Score & Multiplier
        gc.setFont(regularFont);
        gc.setFill(Color.web("#f59e0b"));
        gc.fillText(String.format("SCORE: %06d", player.getScore()), centerX - 60, y + 54);

        if (player.getKillCombo() > 1) {
            gc.setFill(Color.web("#f43f5e"));
            gc.fillText(String.format("COMBO x%d!", player.getKillCombo()), centerX + 75, y + 54);
        }
    }

    private void renderThreatMonitor(GraphicsContext gc, double screenW, double screenH, ThreatPriorityQueue threatQueue) {
        double w = 270.0;
        double h = 105.0;
        double x = screenW - w - 24.0;
        double y = screenH - h - 35.0;

        gc.setFill(Color.web("#0a0d12", 0.88));
        gc.fillRoundRect(x, y, w, h, 8, 8);
        gc.setStroke(Color.web("#e11d48", 0.7));
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(x, y, w, h, 8, 8);

        // Header
        gc.setFont(titleFont);
        gc.setFill(Color.web("#f43f5e"));
        gc.fillText("THREAT RADAR (PRIORITY QUEUE)", x + 10, y + 20);

        List<ThreatPriorityQueue.ThreatEntry> top = threatQueue.getTopThreats(2);
        if (top.isEmpty()) {
            gc.setFont(smallFont);
            gc.setFill(Color.web("#64748b"));
            gc.fillText("NO HOSTILES DETECTED IN VICINITY", x + 10, y + 55);
            return;
        }

        gc.setFont(smallFont);
        for (int i = 0; i < top.size(); i++) {
            ThreatPriorityQueue.ThreatEntry entry = top.get(i);
            double lineY = y + 46 + i * 26;

            gc.setFill(i == 0 ? Color.web("#ef4444") : Color.web("#f59e0b"));
            gc.fillText(String.format("#%d [%s]", i + 1, entry.getZombie().getType().getDisplayName()), x + 10, lineY);

            gc.setFill(Color.web("#94a3b8"));
            gc.fillText(String.format("Dist: %.0fm | Threat: %.0f", entry.getDistanceToPlayer() / 32.0, entry.getThreatScore()), x + 10, lineY + 13);
        }
    }

    private void renderControlsBar(GraphicsContext gc, double screenW, double screenH) {
        double y = screenH - 12.0;
        gc.setFont(smallFont);
        gc.setFill(Color.web("#64748b"));
        gc.fillText("[WASD] Move  [Shift] Sprint  [Space] Dash  [L-Click] Fire  [R] Reload  [1-4] Weapons  [F] Light  [L] Laser  [F3] DSA Debug  [P] Pause", 30, y);
    }
}

