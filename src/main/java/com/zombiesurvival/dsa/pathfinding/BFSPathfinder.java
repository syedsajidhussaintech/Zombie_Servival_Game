package com.zombiesurvival.dsa.pathfinding;

import com.zombiesurvival.dsa.graph.GameMap;
import com.zombiesurvival.dsa.graph.GraphEdge;
import com.zombiesurvival.dsa.graph.GraphNode;
import com.zombiesurvival.entities.Zombie;
import javafx.geometry.Point2D;

import java.util.*;

/**
 * BFS Pathfinder (Breadth-First Search):
 * 1. Simulates realistic acoustic wave propagation: gunshots & explosions spread through connected corridors.
 * 2. Alerts nearby zombies to the noise source.
 * 3. Finds nearest safe or unvisited nodes.
 * Uses a FIFO Queue (Queue / ArrayDeque) to traverse graph level by level.
 */
public class BFSPathfinder {

    // Metrics for DSA visualization
    private static int lastNodesVisited = 0;
    private static int lastAlertedZombies = 0;
    private static List<GraphNode> lastWaveNodes = new ArrayList<>();
    private static Point2D lastSoundOrigin = null;

    /**
     * Propagates sound from origin through the Graph up to maxHops using BFS.
     * Any zombie standing on a reached node is alerted to investigate the noise source.
     */
    public static int propagateSoundAlert(GameMap map, Point2D soundWorldPos, int maxHops, List<Zombie> zombies) {
        GraphNode startNode = map.getNodeAtWorld(soundWorldPos.getX(), soundWorldPos.getY());
        if (startNode == null) return 0;

        lastSoundOrigin = soundWorldPos;
        lastWaveNodes.clear();

        // FIFO Queue for BFS traversal
        Queue<GraphNode> queue = new ArrayDeque<>();
        Set<GraphNode> visited = new HashSet<>();

        startNode.bfsDistance = 0;
        queue.offer(startNode);
        visited.add(startNode);

        int alertedCount = 0;

        while (!queue.isEmpty()) {
            GraphNode current = queue.poll();
            lastWaveNodes.add(current);

            // Check if any zombie is near this node and alert it
            for (Zombie zombie : zombies) {
                if (zombie.isAlive() && !zombie.isAlerted()) {
                    double dist = Math.hypot(zombie.getX() - current.getWorldX(), zombie.getY() - current.getWorldY());
                    if (dist < GameMap.TILE_SIZE * 0.9) {
                        zombie.alertToSound(soundWorldPos);
                        alertedCount++;
                    }
                }
            }

            // If we reached max acoustic hop depth, don't expand further
            if (current.bfsDistance >= maxHops) {
                continue;
            }

            // Expand 8-way neighbors
            for (GraphEdge edge : current.getNeighbors()) {
                GraphNode neighbor = edge.getTo();
                if (neighbor.isWalkable() && !visited.contains(neighbor)) {
                    neighbor.bfsDistance = current.bfsDistance + 1;
                    visited.add(neighbor);
                    queue.offer(neighbor);
                }
            }
        }

        // Clean up bfsDistance on visited nodes
        for (GraphNode node : visited) {
            node.bfsDistance = -1;
        }

        lastNodesVisited = visited.size();
        lastAlertedZombies = alertedCount;
        return alertedCount;
    }

    /**
     * Finds nearest walkable node around an obstacle or arbitrary world position using BFS.
     */
    public static GraphNode findNearestWalkable(GameMap map, int startGx, int startGy, int maxRadius) {
        GraphNode start = map.getNode(startGx, startGy);
        if (start != null && start.isWalkable()) return start;

        Queue<GraphNode> queue = new ArrayDeque<>();
        Set<GraphNode> visited = new HashSet<>();

        if (start != null) {
            queue.offer(start);
            visited.add(start);
        }

        while (!queue.isEmpty()) {
            GraphNode curr = queue.poll();
            if (curr.isWalkable()) {
                return curr;
            }

            if (curr.bfsDistance >= maxRadius) continue;

            for (GraphEdge edge : curr.getNeighbors()) {
                GraphNode neighbor = edge.getTo();
                if (!visited.contains(neighbor)) {
                    neighbor.bfsDistance = curr.bfsDistance + 1;
                    visited.add(neighbor);
                    queue.offer(neighbor);
                }
            }
        }

        for (GraphNode n : visited) n.bfsDistance = -1;
        return null;
    }

    public static int getLastNodesVisited() { return lastNodesVisited; }
    public static int getLastAlertedZombies() { return lastAlertedZombies; }
    public static List<GraphNode> getLastWaveNodes() { return lastWaveNodes; }
    public static Point2D getLastSoundOrigin() { return lastSoundOrigin; }
}

