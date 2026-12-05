package com.zombiesurvival.dsa.graph;

/**
 * Represents a weighted edge between two nodes in the navigation Graph.
 */
public class GraphEdge {
    private final GraphNode from;
    private final GraphNode to;
    private final double baseWeight;

    public GraphEdge(GraphNode from, GraphNode to, double baseWeight) {
        this.from = from;
        this.to = to;
        this.baseWeight = baseWeight;
    }

    public GraphNode getFrom() {
        return from;
    }

    public GraphNode getTo() {
        return to;
    }

    public double getWeight() {
        // Effective weight incorporates the destination node's terrain cost
        return baseWeight * to.getTraversalCost();
    }
}

