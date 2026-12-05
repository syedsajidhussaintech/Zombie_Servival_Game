package com.zombiesurvival.dsa.collision;

import com.zombiesurvival.entities.Entity;

import java.util.*;

/**
 * Spatial Hash Grid:
 * Partitions world space into uniform grid cells to accelerate collision detection queries
 * from O(N^2) brute force to O(N) average time complexity.
 */
public class SpatialHashGrid<T extends Entity> {
    private final double cellSize;
    private final Map<Long, List<T>> grid;

    public SpatialHashGrid(double cellSize) {
        this.cellSize = cellSize;
        this.grid = new HashMap<>();
    }

    public void clear() {
        grid.clear();
    }

    private long hash(int cellX, int cellY) {
        return (((long) cellX) << 32) ^ (cellY & 0xFFFFFFFFL);
    }

    public void insert(T entity) {
        int minCellX = (int) Math.floor((entity.getX() - entity.getRadius()) / cellSize);
        int maxCellX = (int) Math.floor((entity.getX() + entity.getRadius()) / cellSize);
        int minCellY = (int) Math.floor((entity.getY() - entity.getRadius()) / cellSize);
        int maxCellY = (int) Math.floor((entity.getY() + entity.getRadius()) / cellSize);

        for (int cx = minCellX; cx <= maxCellX; cx++) {
            for (int cy = minCellY; cy <= maxCellY; cy++) {
                long key = hash(cx, cy);
                grid.computeIfAbsent(key, k -> new ArrayList<>(4)).add(entity);
            }
        }
    }

    public Set<T> getPotentialCollisions(double x, double y, double radius) {
        Set<T> candidates = new HashSet<>();
        int minCellX = (int) Math.floor((x - radius) / cellSize);
        int maxCellX = (int) Math.floor((x + radius) / cellSize);
        int minCellY = (int) Math.floor((y - radius) / cellSize);
        int maxCellY = (int) Math.floor((y + radius) / cellSize);

        for (int cx = minCellX; cx <= maxCellX; cx++) {
            for (int cy = minCellY; cy <= maxCellY; cy++) {
                long key = hash(cx, cy);
                List<T> list = grid.get(key);
                if (list != null) {
                    candidates.addAll(list);
                }
            }
        }
        return candidates;
    }

    public int getBucketCount() {
        return grid.size();
    }
}

