package com.zombiesurvival.dsa.collections;

import com.zombiesurvival.entities.Player;
import com.zombiesurvival.entities.Zombie;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Priority Queue (Max-Heap):
 * Ranks active zombies by threat level based on ZombieType, proximity to player,
 * active aggression state, and remaining vitality.
 * Enables the engine to allocate pathfinding compute slots to the highest threats
 * and renders tactical priority targeting in the HUD.
 */
public class ThreatPriorityQueue {

    public static class ThreatEntry implements Comparable<ThreatEntry> {
        private final Zombie zombie;
        private final double threatScore;
        private final double distanceToPlayer;

        public ThreatEntry(Zombie zombie, double threatScore, double distanceToPlayer) {
            this.zombie = zombie;
            this.threatScore = threatScore;
            this.distanceToPlayer = distanceToPlayer;
        }

        public Zombie getZombie() { return zombie; }
        public double getThreatScore() { return threatScore; }
        public double getDistanceToPlayer() { return distanceToPlayer; }

        @Override
        public int compareTo(ThreatEntry other) {
            // Max-Heap: Higher threat score comes first
            return Double.compare(other.threatScore, this.threatScore);
        }
    }

    private final PriorityQueue<ThreatEntry> heap;
    private final List<ThreatEntry> cachedTopList;

    public ThreatPriorityQueue() {
        this.heap = new PriorityQueue<>();
        this.cachedTopList = new ArrayList<>();
    }

    /**
     * Rebuilds the Priority Queue heap given the current world state.
     */
    public void update(List<Zombie> zombies, Player player) {
        heap.clear();
        cachedTopList.clear();

        if (zombies == null || player == null || !player.isAlive()) {
            return;
        }

        for (Zombie z : zombies) {
            if (!z.isAlive()) continue;

            double dist = z.distanceTo(player);
            double baseScore = z.getType().getBaseThreatScore();

            // Closer zombies represent exponentially higher imminent threat
            double proximityScore = 6500.0 / (dist + 50.0);

            // Active chasers rank higher than wandering zombies
            double aggressionBonus = z.isAlerted() ? 250.0 : 0.0;

            // Health fraction weighting
            double healthBonus = (z.getHealth() / z.getMaxHealth()) * 100.0;

            double totalThreat = baseScore + proximityScore + aggressionBonus + healthBonus;

            heap.offer(new ThreatEntry(z, totalThreat, dist));
        }

        // Cache top elements for inspection without destroying heap
        PriorityQueue<ThreatEntry> copy = new PriorityQueue<>(heap);
        while (!copy.isEmpty() && cachedTopList.size() < 10) {
            cachedTopList.add(copy.poll());
        }
    }

    public ThreatEntry peekHighestThreat() {
        return heap.peek();
    }

    public ThreatEntry pollHighestThreat() {
        return heap.poll();
    }

    public List<ThreatEntry> getTopThreats(int count) {
        int limit = Math.min(count, cachedTopList.size());
        return cachedTopList.subList(0, limit);
    }

    public int size() {
        return heap.size();
    }
}

