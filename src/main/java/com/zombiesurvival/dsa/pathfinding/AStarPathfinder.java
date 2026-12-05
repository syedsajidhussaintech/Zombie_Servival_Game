package com.zombiesurvival.dsa.pathfinding;

import com.zombiesurvival.dsa.graph.GameMap;
import com.zombiesurvival.dsa.graph.GraphEdge;
import com.zombiesurvival.dsa.graph.GraphNode;
import javafx.geometry.Point2D;

import java.util.*;

/**
 * A* Pathfinder:
 * Computes optimal obstacle-avoidance paths for zombies toward the player.
 * Uses a Priority Queue (Min-Heap) for the open set based on f(n) = g(n) + h(n).
 */
public class AStarPathfinder {

    // Performance & metrics tracking for DSA overlay
    private static int lastNodesEvaluated = 0;
    private static double lastExecutionTimeMs = 0;
    private static int totalCalculations = 0;

    /**
     * Calculates the shortest path from startNode to targetNode using A* on the GameMap navigation graph.
     * Returns a list of world-space Point2D waypoints for the zombie to follow.
     */
    public static List<Point2D> findPath(GameMap map, GraphNode startNode, GraphNode targetNode) {
        if (startNode == null || targetNode == null || !startNode.isWalkable()) {
            return Collections.emptyList();
        }

        // If target is directly on an obstacle, find nearest walkable neighbor
        if (!targetNode.isWalkable()) {
            GraphNode nearest = findNearestWalkableNeighbor(targetNode);
            if (nearest == null) return Collections.emptyList();
            targetNode = nearest;
        }

        if (startNode.equals(targetNode)) {
            List<Point2D> immediate = new ArrayList<>();
            immediate.add(new Point2D(targetNode.getWorldX(), targetNode.getWorldY()));
            return immediate;
        }

        long startTime = System.nanoTime();
        totalCalculations++;

        // Reset temporary search state on nodes visited
        // To be extremely fast without scanning entire map, keep track of visited nodes to reset later
        List<GraphNode> touchedNodes = new ArrayList<>();

        PriorityQueue<GraphNode> openSet = new PriorityQueue<>(Comparator.comparingDouble(a -> a.fCost));
        Set<GraphNode> closedSet = new HashSet<>();

        startNode.gCost = 0;
        startNode.hCost = heuristic(startNode, targetNode);
        startNode.fCost = startNode.gCost + startNode.hCost;
        startNode.parent = null;
        startNode.inOpenSet = true;

        openSet.add(startNode);
        touchedNodes.add(startNode);

        GraphNode bestNodeSoFar = startNode;
        double minH = startNode.hCost;
        int evaluatedCount = 0;
        boolean reached = false;

        while (!openSet.isEmpty()) {
            GraphNode current = openSet.poll();
            current.inOpenSet = false;
            closedSet.add(current);
            evaluatedCount++;

            if (current.equals(targetNode)) {
                bestNodeSoFar = current;
                reached = true;
                break;
            }

            // Track closest node in case exact path is blocked
            if (current.hCost < minH) {
                minH = current.hCost;
                bestNodeSoFar = current;
            }

            // Expand 8-way neighbors from GraphNode adjacency list
            for (GraphEdge edge : current.getNeighbors()) {
                GraphNode neighbor = edge.getTo();
                if (!neighbor.isWalkable() || closedSet.contains(neighbor)) {
                    continue;
                }

                double tentativeGCost = current.gCost + edge.getWeight();

                if (!neighbor.inOpenSet || tentativeGCost < neighbor.gCost) {
                    neighbor.parent = current;
                    neighbor.gCost = tentativeGCost;
                    neighbor.hCost = heuristic(neighbor, targetNode);
                    neighbor.fCost = neighbor.gCost + neighbor.hCost;

                    if (!neighbor.inOpenSet) {
                        neighbor.inOpenSet = true;
                        openSet.add(neighbor);
                        touchedNodes.add(neighbor);
                    } else {
                        // Re-sort priority queue
                        openSet.remove(neighbor);
                        openSet.add(neighbor);
                    }
                }
            }

            // Safety limit to avoid infinite search in open area
            if (evaluatedCount > 1200) {
                break;
            }
        }

        // Reconstruct path
        List<Point2D> path = new ArrayList<>();
        GraphNode curr = reached ? targetNode : bestNodeSoFar;
        while (curr != null) {
            path.add(new Point2D(curr.getWorldX(), curr.getWorldY()));
            curr = curr.parent;
        }
        Collections.reverse(path);

        // Reset touched nodes so next search starts clean
        for (GraphNode n : touchedNodes) {
            n.resetSearchState();
        }

        // Record metrics
        lastNodesEvaluated = evaluatedCount;
        lastExecutionTimeMs = (System.nanoTime() - startTime) / 1_000_000.0;

        // Path smoothing: prune unnecessary waypoints if direct line of sight exists
        return smoothPath(map, path);
    }

    /**
     * Euclidean heuristic distance for 8-way directional navigation.
     */
    private static double heuristic(GraphNode a, GraphNode b) {
        double dx = a.getGridX() - b.getGridX();
        double dy = a.getGridY() - b.getGridY();
        return Math.sqrt(dx * dx + dy * dy);
    }

    private static GraphNode findNearestWalkableNeighbor(GraphNode obstacle) {
        for (GraphEdge edge : obstacle.getNeighbors()) {
            if (edge.getTo().isWalkable()) return edge.getTo();
        }
        return null;
    }

    /**
     * Path Smoothing:
     * Removes intermediate zigzag waypoints if a direct raycast line between two waypoints is obstacle-free.
     * Makes zombie movement appear natural and fluid.
     */
    private static List<Point2D> smoothPath(GameMap map, List<Point2D> originalPath) {
        if (originalPath.size() <= 2) return originalPath;

        List<Point2D> smoothed = new ArrayList<>();
        smoothed.add(originalPath.get(0));

        int currentIndex = 0;
        while (currentIndex < originalPath.size() - 1) {
            int furthestVisible = currentIndex + 1;
            // Look ahead as far as possible
            for (int i = originalPath.size() - 1; i > currentIndex + 1; i--) {
                if (hasLineOfSight(map, originalPath.get(currentIndex), originalPath.get(i))) {
                    furthestVisible = i;
                    break;
                }
            }
            smoothed.add(originalPath.get(furthestVisible));
            currentIndex = furthestVisible;
        }

        return smoothed;
    }

    /**
     * Bresenham-like raycast check across tile grid to confirm clear line of sight.
     */
    public static boolean hasLineOfSight(GameMap map, Point2D p1, Point2D p2) {
        double dist = p1.distance(p2);
        int steps = (int) (dist / (GameMap.TILE_SIZE * 0.4)) + 1;

        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double x = p1.getX() + (p2.getX() - p1.getX()) * t;
            double y = p1.getY() + (p2.getY() - p1.getY()) * t;

            GraphNode node = map.getNodeAtWorld(x, y);
            if (node == null || !node.isWalkable()) {
                return false;
            }
        }
        return true;
    }

    public static int getLastNodesEvaluated() { return lastNodesEvaluated; }
    public static double getLastExecutionTimeMs() { return lastExecutionTimeMs; }
    public static int getTotalCalculations() { return totalCalculations; }
}

