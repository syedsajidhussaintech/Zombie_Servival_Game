package com.zombiesurvival.dsa.collections;

import com.zombiesurvival.entities.ZombieType;
import javafx.geometry.Point2D;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.Random;

/**
 * Queue (FIFO):
 * Manages upcoming zombie wave spawns. Each wave enqueues a sequence of Zombie spawn tasks.
 * Dequeues them sequentially based on elapsed game time and spawn intervals.
 */
public class SpawnWaveQueue {

    public static class SpawnTask {
        private final ZombieType type;
        private final Point2D spawnLocation;
        private final double delayBeforeNext;

        public SpawnTask(ZombieType type, Point2D spawnLocation, double delayBeforeNext) {
            this.type = type;
            this.spawnLocation = spawnLocation;
            this.delayBeforeNext = delayBeforeNext;
        }

        public ZombieType getType() { return type; }
        public Point2D getSpawnLocation() { return spawnLocation; }
        public double getDelayBeforeNext() { return delayBeforeNext; }
    }

    private final Queue<SpawnTask> queue;
    private final List<Point2D> spawnPoints;
    private final Random random;

    private int currentWave;
    private int totalSpawnedInWave;
    private int totalPlannedForWave;
    private double spawnTimer;
    private double waveIntermissionTimer;
    private boolean inIntermission;

    public SpawnWaveQueue(List<Point2D> spawnPoints) {
        this.queue = new ArrayDeque<>();
        this.spawnPoints = spawnPoints;
        this.random = new Random();
        this.currentWave = 0;
        this.spawnTimer = 0.0;
        this.waveIntermissionTimer = 3.0; // Start initial wave after 3s
        this.inIntermission = true;
    }

    public void update(double deltaTime, SpawnCallback callback, int aliveZombiesCount) {
        if (inIntermission) {
            waveIntermissionTimer -= deltaTime;
            if (waveIntermissionTimer <= 0) {
                inIntermission = false;
                startNextWave();
            }
            return;
        }

        // Dequeue next spawn if timer is ready and queue is not empty
        if (!queue.isEmpty()) {
            spawnTimer -= deltaTime;
            if (spawnTimer <= 0) {
                SpawnTask task = queue.poll(); // FIFO Dequeue
                if (task != null) {
                    callback.spawnZombie(task.getType(), task.getSpawnLocation());
                    totalSpawnedInWave++;
                    spawnTimer = task.getDelayBeforeNext();
                }
            }
        } else {
            // Queue is depleted: Check if all spawned zombies in wave have been defeated
            if (aliveZombiesCount == 0) {
                inIntermission = true;
                waveIntermissionTimer = 7.0; // 7 second breather between waves
            }
        }
    }

    private void startNextWave() {
        currentWave++;
        queue.clear();
        totalSpawnedInWave = 0;

        int count = 6 + currentWave * 4;
        totalPlannedForWave = count;

        for (int i = 0; i < count; i++) {
            Point2D spawnPos = spawnPoints.get(random.nextInt(spawnPoints.size()));
            // Slight jitter around spawn point so they don't overlap exactly
            double jx = spawnPos.getX() + (random.nextDouble() - 0.5) * 30.0;
            double jy = spawnPos.getY() + (random.nextDouble() - 0.5) * 30.0;
            Point2D actualPos = new Point2D(jx, jy);

            ZombieType type = selectTypeForWave(currentWave, i, count);
            double delay = Math.max(0.4, 1.4 - (currentWave * 0.08));

            queue.offer(new SpawnTask(type, actualPos, delay)); // FIFO Enqueue
        }
    }

    private ZombieType selectTypeForWave(int wave, int index, int total) {
        // Boss spawn on wave 5, 10, etc.
        if (wave % 5 == 0 && index == total - 1) {
            return ZombieType.BOSS;
        }

        double roll = random.nextDouble();
        if (wave == 1) {
            return ZombieType.WALKER;
        } else if (wave == 2) {
            return roll < 0.25 ? ZombieType.RUNNER : ZombieType.WALKER;
        } else if (wave == 3) {
            if (roll < 0.3) return ZombieType.RUNNER;
            if (roll < 0.5) return ZombieType.SPITTER;
            return ZombieType.WALKER;
        } else if (wave == 4) {
            if (roll < 0.2) return ZombieType.BRUTE;
            if (roll < 0.5) return ZombieType.RUNNER;
            if (roll < 0.7) return ZombieType.SPITTER;
            return ZombieType.WALKER;
        } else {
            // Wave 5+
            if (roll < 0.15) return ZombieType.BRUTE;
            if (roll < 0.40) return ZombieType.RUNNER;
            if (roll < 0.65) return ZombieType.SPITTER;
            return ZombieType.WALKER;
        }
    }

    @FunctionalInterface
    public interface SpawnCallback {
        void spawnZombie(ZombieType type, Point2D position);
    }

    public int getCurrentWave() { return currentWave; }
    public int getQueueSize() { return queue.size(); }
    public int getTotalPlannedForWave() { return totalPlannedForWave; }
    public int getTotalSpawnedInWave() { return totalSpawnedInWave; }
    public boolean isInIntermission() { return inIntermission; }
    public double getWaveIntermissionTimer() { return waveIntermissionTimer; }
    public SpawnTask peekNextSpawn() { return queue.peek(); }
}

