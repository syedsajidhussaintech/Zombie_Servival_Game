package com.zombiesurvival.dsa.sorting;

import java.util.ArrayList;
import java.util.List;

/**
 * Scoreboard & Leaderboard Manager:
 * Maintains player survival scores and ranks them using a custom QuickSort algorithm.
 */
public class ScoreManager {

    public static class ScoreEntry {
        private final String playerName;
        private final int score;
        private final int wave;
        private final int kills;
        private final double accuracy;
        private final double survivalTimeSeconds;

        public ScoreEntry(String playerName, int score, int wave, int kills, double accuracy, double survivalTimeSeconds) {
            this.playerName = playerName;
            this.score = score;
            this.wave = wave;
            this.kills = kills;
            this.accuracy = accuracy;
            this.survivalTimeSeconds = survivalTimeSeconds;
        }

        public String getPlayerName() { return playerName; }
        public int getScore() { return score; }
        public int getWave() { return wave; }
        public int getKills() { return kills; }
        public double getAccuracy() { return accuracy; }
        public double getSurvivalTimeSeconds() { return survivalTimeSeconds; }
    }

    private final List<ScoreEntry> highScores;

    public ScoreManager() {
        this.highScores = new ArrayList<>();
        // Seed initial benchmark tactical survivor records
        highScores.add(new ScoreEntry("Ghost-Actual", 14200, 8, 94, 82.5, 345.0));
        highScores.add(new ScoreEntry("Viper-One", 9850, 6, 68, 76.1, 260.0));
        highScores.add(new ScoreEntry("Soap", 6400, 4, 45, 71.4, 180.0));
        highScores.add(new ScoreEntry("Reaper-6", 21500, 11, 142, 88.0, 520.0));
        highScores.add(new ScoreEntry("Rookie", 2200, 2, 16, 55.0, 85.0));

        sortLeaderboard();
    }

    public void addScore(ScoreEntry entry) {
        highScores.add(entry);
        sortLeaderboard();
    }

    /**
     * Custom QuickSort implementation:
     * Sorts the high-score list in descending order by score (and secondary by wave survived).
     */
    public void sortLeaderboard() {
        if (highScores.size() <= 1) return;
        quickSort(highScores, 0, highScores.size() - 1);
    }

    private void quickSort(List<ScoreEntry> list, int low, int high) {
        if (low < high) {
            int pi = partition(list, low, high);
            quickSort(list, low, pi - 1);
            quickSort(list, pi + 1, high);
        }
    }

    private int partition(List<ScoreEntry> list, int low, int high) {
        ScoreEntry pivot = list.get(high);
        int i = low - 1;

        for (int j = low; j < high; j++) {
            // Descending order comparison: higher score ranks earlier
            if (compareEntries(list.get(j), pivot) > 0) {
                i++;
                swap(list, i, j);
            }
        }
        swap(list, i + 1, high);
        return i + 1;
    }

    private int compareEntries(ScoreEntry a, ScoreEntry b) {
        if (a.getScore() != b.getScore()) {
            return Integer.compare(a.getScore(), b.getScore());
        }
        return Integer.compare(a.getWave(), b.getWave());
    }

    private void swap(List<ScoreEntry> list, int i, int j) {
        ScoreEntry temp = list.get(i);
        list.set(i, list.get(j));
        list.set(j, temp);
    }

    public List<ScoreEntry> getHighScores() {
        return highScores;
    }
}

