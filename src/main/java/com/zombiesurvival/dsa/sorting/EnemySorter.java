package com.zombiesurvival.dsa.sorting;

import com.zombiesurvival.entities.Player;
import com.zombiesurvival.entities.Zombie;

import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic Enemy Ranking Sorter:
 * Evaluates active zombies and sorts them using a custom MergeSort implementation.
 * Used for the live "Threat Analysis Ranking" in HUD and Pause Menu.
 */
public class EnemySorter {

    public static class RankedEnemy {
        private final Zombie zombie;
        private final double distance;
        private final double threatScore;

        public RankedEnemy(Zombie zombie, double distance, double threatScore) {
            this.zombie = zombie;
            this.distance = distance;
            this.threatScore = threatScore;
        }

        public Zombie getZombie() { return zombie; }
        public double getDistance() { return distance; }
        public double getThreatScore() { return threatScore; }
    }

    public enum SortCriteria {
        THREAT_DESCENDING,
        DISTANCE_ASCENDING,
        HEALTH_DESCENDING
    }

    /**
     * Ranks and sorts active zombies by the selected criteria using MergeSort.
     */
    public static List<RankedEnemy> rankEnemies(List<Zombie> zombies, Player player, SortCriteria criteria) {
        List<RankedEnemy> list = new ArrayList<>();
        if (zombies == null || player == null) return list;

        for (Zombie z : zombies) {
            if (z.isAlive()) {
                double dist = z.distanceTo(player);
                double threat = z.getType().getBaseThreatScore() + (5000.0 / (dist + 40.0));
                list.add(new RankedEnemy(z, dist, threat));
            }
        }

        if (list.size() > 1) {
            mergeSort(list, 0, list.size() - 1, criteria);
        }

        return list;
    }

    private static void mergeSort(List<RankedEnemy> list, int left, int right, SortCriteria criteria) {
        if (left < right) {
            int mid = left + (right - left) / 2;
            mergeSort(list, left, mid, criteria);
            mergeSort(list, mid + 1, right, criteria);
            merge(list, left, mid, right, criteria);
        }
    }

    private static void merge(List<RankedEnemy> list, int left, int mid, int right, SortCriteria criteria) {
        int n1 = mid - left + 1;
        int n2 = right - mid;

        List<RankedEnemy> leftList = new ArrayList<>(n1);
        List<RankedEnemy> rightList = new ArrayList<>(n2);

        for (int i = 0; i < n1; i++) leftList.add(list.get(left + i));
        for (int j = 0; j < n2; j++) rightList.add(list.get(mid + 1 + j));

        int i = 0, j = 0, k = left;

        while (i < n1 && j < n2) {
            if (compareRanked(leftList.get(i), rightList.get(j), criteria) <= 0) {
                list.set(k, leftList.get(i));
                i++;
            } else {
                list.set(k, rightList.get(j));
                j++;
            }
            k++;
        }

        while (i < n1) {
            list.set(k, leftList.get(i));
            i++;
            k++;
        }

        while (j < n2) {
            list.set(k, rightList.get(j));
            j++;
            k++;
        }
    }

    private static int compareRanked(RankedEnemy a, RankedEnemy b, SortCriteria criteria) {
        return switch (criteria) {
            case THREAT_DESCENDING -> Double.compare(b.getThreatScore(), a.getThreatScore());
            case DISTANCE_ASCENDING -> Double.compare(a.getDistance(), b.getDistance());
            case HEALTH_DESCENDING -> Double.compare(b.getZombie().getHealth(), a.getZombie().getHealth());
        };
    }
}

