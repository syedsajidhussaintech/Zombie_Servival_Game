package com.zombiesurvival.ui;

import com.zombiesurvival.dsa.sorting.ScoreManager;
import com.zombiesurvival.entities.Player;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.List;

/**
 * Scoreboard & Pause / Game Over Overlay:
 * Renders the QuickSorted Leaderboard and survival run statistics.
 */
public class ScoreboardOverlay {

    private final Font titleFont = Font.font("Consolas", FontWeight.BOLD, 36);
    private final Font headerFont = Font.font("Consolas", FontWeight.BOLD, 18);
    private final Font monoFont = Font.font("Consolas", FontWeight.NORMAL, 14);

    public void render(
            GraphicsContext gc,
            double screenW,
            double screenH,
            boolean isGameOver,
            boolean isPaused,
            Player player,
            int currentWave,
            double survivalTime,
            ScoreManager scoreManager
    ) {
        if (!isGameOver && !isPaused) return;

        gc.save();

        // Dark dimming backdrop
        gc.setFill(Color.color(0.02, 0.04, 0.07, 0.88));
        gc.fillRect(0, 0, screenW, screenH);

        double centerX = screenW / 2.0;
        double centerY = screenH / 2.0;

        // Title
        gc.setFont(titleFont);
        if (isGameOver) {
            gc.setFill(Color.web("#ef4444"));
            gc.fillText("M.I.A. - SURVIVOR ELIMINATED", centerX - 260, centerY - 180);
        } else {
            gc.setFill(Color.web("#38bdf8"));
            gc.fillText("TACTICAL PAUSE / STATUS", centerX - 240, centerY - 180);
        }

        // Current Run Statistics Box
        double boxW = 560.0;
        double boxH = 100.0;
        double boxX = centerX - boxW / 2.0;
        double boxY = centerY - 150.0;

        gc.setFill(Color.web("#0e1726", 0.9));
        gc.fillRoundRect(boxX, boxY, boxW, boxH, 8, 8);
        gc.setStroke(Color.web("#1e293b"));
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(boxX, boxY, boxW, boxH, 8, 8);

        gc.setFont(monoFont);
        gc.setFill(Color.web("#f8fafc"));
        gc.fillText(String.format("SCORE: %06d   |   WAVE REACHED: %02d   |   KILLS: %d",
                player.getScore(), currentWave, player.getKills()), boxX + 24, boxY + 38);
        gc.fillText(String.format("ACCURACY: %.1f%%   |   SURVIVAL TIME: %.0fs",
                player.getAccuracy(), survivalTime), boxX + 24, boxY + 68);

        // Leaderboard Box (QuickSorted by ScoreManager)
        double lbW = 560.0;
        double lbH = 210.0;
        double lbX = centerX - lbW / 2.0;
        double lbY = centerY - 30.0;

        gc.setFill(Color.web("#0a0f18", 0.9));
        gc.fillRoundRect(lbX, lbY, lbW, lbH, 8, 8);
        gc.setStroke(Color.web("#38bdf8", 0.6));
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(lbX, lbY, lbW, lbH, 8, 8);

        gc.setFont(headerFont);
        gc.setFill(Color.web("#38bdf8"));
        gc.fillText("QUICKSORTED TACTICAL LEADERBOARD", lbX + 20, lbY + 30);

        gc.setFont(monoFont);
        gc.setFill(Color.web("#94a3b8"));
        gc.fillText(String.format("%-4s %-16s %-8s %-6s %-8s", "RANK", "OPERATOR", "SCORE", "WAVE", "ACCURACY"), lbX + 20, lbY + 58);

        List<ScoreManager.ScoreEntry> list = scoreManager.getHighScores();
        double lineY = lbY + 84;
        for (int i = 0; i < Math.min(5, list.size()); i++) {
            ScoreManager.ScoreEntry entry = list.get(i);
            gc.setFill(i == 0 ? Color.web("#facc15") : Color.web("#e2e8f0"));
            gc.fillText(String.format("#%-3d %-16s %-8d %-6d %5.1f%%",
                    i + 1, entry.getPlayerName(), entry.getScore(), entry.getWave(), entry.getAccuracy()), lbX + 20, lineY);
            lineY += 24;
        }

        // Action Hints
        gc.setFont(headerFont);
        gc.setFill(Color.web("#22c55e"));
        if (isGameOver) {
            gc.fillText("PRESS [ENTER] OR [SPACE] TO REDEPLOY", centerX - 180, centerY + 220);
        } else {
            gc.fillText("PRESS [P] OR [ESC] TO RESUME OPERATION", centerX - 190, centerY + 220);
        }

        gc.restore();
    }
}

