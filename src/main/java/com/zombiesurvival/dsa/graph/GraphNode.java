package com.zombiesurvival.dsa.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Represents a node in the navigational Graph representing the game map.
 * Used by A* pathfinding and BFS sound/alert propagation.
 */
public class GraphNode {
    private final int gridX;
    private final int gridY;
    private final double worldX;
    private final double worldY;

    private boolean walkable;
    private double traversalCost; // 1.0 for normal floor, higher for rubble/blood puddles
    private final List<GraphEdge> neighbors;

    // A* and BFS transient calculation fields
    public double gCost; // Distance from start
    public double hCost; // Heuristic distance to target
    public double fCost; // gCost + hCost
    public GraphNode parent;
    public boolean inClosedSet;
    public boolean inOpenSet;
    public int bfsDistance; // BFS step distance / hop count

    public GraphNode(int gridX, int gridY, double worldX, double worldY, boolean walkable) {
        this.gridX = gridX;
        this.gridY = gridY;
        this.worldX = worldX;
        this.worldY = worldY;
        this.walkable = walkable;
        this.traversalCost = 1.0;
        this.neighbors = new ArrayList<>(8);
        resetSearchState();
    }

    public void resetSearchState() {
        this.gCost = Double.POSITIVE_INFINITY;
        this.hCost = 0;
        this.fCost = Double.POSITIVE_INFINITY;
        this.parent = null;
        this.inClosedSet = false;
        this.inOpenSet = false;
        this.bfsDistance = -1;
    }

    public void addNeighbor(GraphNode neighbor, double weight) {
        neighbors.add(new GraphEdge(this, neighbor, weight));
    }

    public int getGridX() { return gridX; }
    public int getGridY() { return gridY; }
    public double getWorldX() { return worldX; }
    public double getWorldY() { return worldY; }

    public boolean isWalkable() { return walkable; }
    public void setWalkable(boolean walkable) { this.walkable = walkable; }

    public double getTraversalCost() { return traversalCost; }
    public void setTraversalCost(double traversalCost) { this.traversalCost = traversalCost; }

    public List<GraphEdge> getNeighbors() { return neighbors; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GraphNode graphNode = (GraphNode) o;
        return gridX == graphNode.gridX && gridY == graphNode.gridY;
    }

    @Override
    public int hashCode() {
        return Objects.hash(gridX, gridY);
    }

    @Override
    public String toString() {
        return String.format("Node(%d,%d,walk=%b)", gridX, gridY, walkable);
    }
}

