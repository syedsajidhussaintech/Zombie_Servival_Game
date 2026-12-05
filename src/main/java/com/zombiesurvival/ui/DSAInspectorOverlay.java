package com.zombiesurvival.ui;

import com.zombiesurvival.dsa.collections.SpawnWaveQueue;
import com.zombiesurvival.dsa.collections.ThreatPriorityQueue;
import com.zombiesurvival.dsa.collision.CollisionSystem;
import com.zombiesurvival.dsa.graph.GameMap;
import com.zombiesurvival.dsa.graph.GraphNode;
import com.zombiesurvival.dsa.pathfinding.AStarPathfinder;
import com.zombiesurvival.dsa.pathfinding.BFSPathfinder;
import com.zombiesurvival.dsa.registry.EntityRegistry;
import com.zombiesurvival.dsa.sorting.EnemySorter;
import com.zombiesurvival.engine.Camera2D;
import com.zombiesurvival.entities.Player;
import com.zombiesurvival.entities.Zombie;
import javafx.geometry.Point2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.List;

/**
 * Real-time DSA Debug and Inspector Overlay.
 * Visualizes Graph, BFS, A*, Queue, Priority Queue, HashMap, Sorting, and Collision Detection
 * directly in the running simulation.
 */
public class DSAInspectorOverlay {

    private boolean enabled = false;
    private final Font monoBold = Font.font("Consolas", FontWeight.BOLD, 12);
    private final Font monoRegular = Font.font("Consolas", FontWeight.NORMAL, 11);

    public void toggle() {
        this.enabled = !this.enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void render(
            GraphicsContext gc,
            double screenW,
            double screenH,
            Camera2D camera,
            GameMap map,
            Player player,
            EntityRegistry registry,
            SpawnWaveQueue waveQueue,
            ThreatPriorityQueue threatQueue,
            CollisionSystem collisionSystem
    ) {
        if (!enabled) return;

        gc.save();

        // 1. World-Space Visualizations (Translate by camera offset)
        gc.save();
        gc.translate(-camera.getRenderOriginX(), -camera.getRenderOriginY());

        // A. Visual Graph Navigation Nodes & Obstacles
        renderGraphNodes(gc, camera, map);

        // B. Visual BFS Gunshot Sound Wavefront
        renderBFSWavefront(gc);

        // C. Visual A* Paths for active chasers
        renderAStarPaths(gc, registry);

        // D. Visual Priority Queue #1 Threat Target Lock
        renderPriorityQueueTarget(gc, threatQueue);

        // E. Visual Collision Hitboxes & Spatial Grid
        renderHitboxes(gc, player, registry);

        gc.restore();

        // 2. Screen-Space DSA Metrics Dashboard Panel
        renderDSADashboard(gc, screenW, screenH, player, registry, waveQueue, threatQueue, collisionSystem);

        gc.restore();
    }

    private void renderGraphNodes(GraphicsContext gc, Camera2D camera, GameMap map) {
        double minX = camera.getRenderOriginX();
        double minY = camera.getRenderOriginY();
        double maxX = minX + camera.getViewportWidth();
        double maxY = minY + camera.getViewportHeight();

        int startX = Math.max(0, (int) (minX / GameMap.TILE_SIZE));
        int endX = Math.min(map.getCols() - 1, (int) (maxX / GameMap.TILE_SIZE));
        int startY = Math.max(0, (int) (minY / GameMap.TILE_SIZE));
        int endY = Math.min(map.getRows() - 1, (int) (maxY / GameMap.TILE_SIZE));

        gc.setLineWidth(1.0);
        for (int x = startX; x <= endX; x++) {
            for (int y = startY; y <= endY; y++) {
                GraphNode node = map.getNode(x, y);
                if (node != null) {
                    // Small dot for graph node
                    gc.setFill(node.isWalkable() ? Color.web("#38bdf8", 0.15) : Color.web("#ef4444", 0.25));
                    gc.fillOval(node.getWorldX() - 2, node.getWorldY() - 2, 4, 4);
                }
            }
        }
    }

    private void renderBFSWavefront(GraphicsContext gc) {
        Point2D origin = BFSPathfinder.getLastSoundOrigin();
        List<GraphNode> waveNodes = BFSPathfinder.getLastWaveNodes();

        if (origin != null && !waveNodes.isEmpty()) {
            gc.setStroke(Color.web("#eab308", 0.45));
            gc.setLineWidth(1.5);
            for (GraphNode node : waveNodes) {
                gc.strokeOval(node.getWorldX() - 10, node.getWorldY() - 10, 20, 20);
            }
            // Center gunshot sound beacon
            gc.setFill(Color.web("#eab308", 0.8));
            gc.fillOval(origin.getX() - 6, origin.getY() - 6, 12, 12);
        }
    }

    private void renderAStarPaths(GraphicsContext gc, EntityRegistry registry) {
        gc.setLineWidth(2.0);
        for (Zombie z : registry.getZombies()) {
            if (z.isAlive() && z.getCurrentPath() != null && !z.getCurrentPath().isEmpty()) {
                List<Point2D> path = z.getCurrentPath();
                gc.setStroke(Color.web("#06b6d4", 0.75));

                // Path segments
                for (int i = 0; i < path.size() - 1; i++) {
                    Point2D p1 = path.get(i);
                    Point2D p2 = path.get(i + 1);
                    gc.strokeLine(p1.getX(), p1.getY(), p2.getX(), p2.getY());
                }

                // Waypoint markers
                gc.setFill(Color.web("#22d3ee"));
                for (Point2D wp : path) {
                    gc.fillOval(wp.getX() - 3, wp.getY() - 3, 6, 6);
                }
            }
        }
    }

    private void renderPriorityQueueTarget(GraphicsContext gc, ThreatPriorityQueue threatQueue) {
        ThreatPriorityQueue.ThreatEntry top = threatQueue.peekHighestThreat();
        if (top != null && top.getZombie().isAlive()) {
            Zombie target = top.getZombie();
            double tx = target.getX();
            double ty = target.getY();
            double r = target.getRadius() + 12.0;

            // Rotating tactical diamond reticle
            double angle = System.currentTimeMillis() * 0.003;
            gc.save();
            gc.translate(tx, ty);
            gc.rotate(Math.toDegrees(angle));

            gc.setStroke(Color.web("#ef4444"));
            gc.setLineWidth(2.0);
            gc.strokePolygon(new double[]{0, r, 0, -r}, new double[]{-r, 0, r, 0}, 4);

            gc.restore();

            // Tactical Text label
            gc.setFont(monoBold);
            gc.setFill(Color.web("#ef4444"));
            gc.fillText(String.format("PRIORITY #1 THREAT [%.0f]", top.getThreatScore()), tx - 65, ty - r - 8);
        }
    }

    private void renderHitboxes(GraphicsContext gc, Player player, EntityRegistry registry) {
        // Player Hitbox
        gc.setStroke(Color.web("#22c55e", 0.8));
        gc.setLineWidth(1.5);
        gc.strokeOval(player.getX() - player.getRadius(), player.getY() - player.getRadius(), player.getRadius() * 2, player.getRadius() * 2);

        // Zombie Hitboxes
        gc.setStroke(Color.web("#ef4444", 0.65));
        for (Zombie z : registry.getZombies()) {
            if (z.isAlive()) {
                gc.strokeOval(z.getX() - z.getRadius(), z.getY() - z.getRadius(), z.getRadius() * 2, z.getRadius() * 2);
            }
        }
    }

    private void renderDSADashboard(
            GraphicsContext gc, double screenW, double screenH,
            Player player, EntityRegistry registry, SpawnWaveQueue waveQueue,
            ThreatPriorityQueue threatQueue, CollisionSystem collisionSystem
    ) {
        double w = 360.0;
        double h = 420.0;
        double x = 24.0;
        double y = 120.0;

        // Dark tactical translucent background
        gc.setFill(Color.web("#050911", 0.92));
        gc.fillRoundRect(x, y, w, h, 10, 10);
        gc.setStroke(Color.web("#0284c7"));
        gc.setLineWidth(2.0);
        gc.strokeRoundRect(x, y, w, h, 10, 10);

        // Header
        gc.setFont(monoBold);
        gc.setFill(Color.web("#38bdf8"));
        gc.fillText("=== DSA & ALGORITHMS INSPECTOR (F3) ===", x + 12, y + 24);

        gc.setFont(monoRegular);
        double lineY = y + 48;
        double lineStep = 18;

        // 1. Graph
        gc.setFill(Color.web("#f8fafc"));
        gc.fillText(String.format("1. GRAPH: 45x35 Grid (%d Nodes, 8-Way Nav)", 45 * 35), x + 12, lineY);
        lineY += lineStep;

        // 2. BFS
        gc.setFill(Color.web("#fbbf24"));
        gc.fillText(String.format("2. BFS: Gunshot Acoustic Wave (Visited: %d)", BFSPathfinder.getLastNodesVisited()), x + 12, lineY);
        lineY += lineStep;

        // 3. A*
        gc.setFill(Color.web("#38bdf8"));
        gc.fillText(String.format("3. A*: Obstacle Avoidance (Nodes: %d | %.2fms)", AStarPathfinder.getLastNodesEvaluated(), AStarPathfinder.getLastExecutionTimeMs()), x + 12, lineY);
        lineY += lineStep;

        // 4. Queue
        gc.setFill(Color.web("#a78bfa"));
        gc.fillText(String.format("4. QUEUE: Wave Spawner (Pending: %d | Done: %d)", waveQueue.getQueueSize(), waveQueue.getTotalSpawnedInWave()), x + 12, lineY);
        lineY += lineStep;

        // 5. Priority Queue
        ThreatPriorityQueue.ThreatEntry top = threatQueue.peekHighestThreat();
        String topStr = top != null ? String.format("%s (%.0f)", top.getZombie().getType().name(), top.getThreatScore()) : "NONE";
        gc.setFill(Color.web("#f43f5e"));
        gc.fillText(String.format("5. PRIORITY QUEUE: Max-Heap (#1: %s)", topStr), x + 12, lineY);
        lineY += lineStep;

        // 6. HashMap
        gc.setFill(Color.web("#34d399"));
        gc.fillText(String.format("6. HASHMAP: O(1) Zombies: %d | Bullets: %d", registry.getActiveZombieCount(), registry.getActiveBulletCount()), x + 12, lineY);
        lineY += lineStep;

        // 7. Sorting
        List<EnemySorter.RankedEnemy> ranked = EnemySorter.rankEnemies(registry.getZombieList(), player, EnemySorter.SortCriteria.THREAT_DESCENDING);
        gc.setFill(Color.web("#fb923c"));
        gc.fillText(String.format("7. SORTING: MergeSorted %d Enemies by Threat", ranked.size()), x + 12, lineY);
        lineY += lineStep;

        // 8. Collision Detection
        gc.setFill(Color.web("#e2e8f0"));
        gc.fillText(String.format("8. COLLISION: Spatial Grid (%d Checks/frame)", collisionSystem.getChecksThisFrame()), x + 12, lineY);
        lineY += lineStep + 6;

        // Kill breakdown table from HashMap
        gc.setFont(monoBold);
        gc.setFill(Color.web("#94a3b8"));
        gc.fillText("--- HASHMAP KILL STATISTICS ---", x + 12, lineY);
        lineY += lineStep;

        gc.setFont(monoRegular);
        for (var entry : registry.getKillStatistics().entrySet()) {
            gc.fillText(String.format(" - %-14s : %d kills", entry.getKey(), entry.getValue()), x + 16, lineY);
            lineY += lineStep;
        }

        // Live sorted top 3 enemies table
        lineY += 6;
        gc.setFont(monoBold);
        gc.setFill(Color.web("#94a3b8"));
        gc.fillText("--- MERGESORTED LIVE ENEMY THREATS ---", x + 12, lineY);
        lineY += lineStep;

        gc.setFont(monoRegular);
        for (int i = 0; i < Math.min(3, ranked.size()); i++) {
            EnemySorter.RankedEnemy re = ranked.get(i);
            gc.fillText(String.format(" #%d %-8s | Dist: %3.0fm | Threat: %4.0f",
                    i + 1, re.getZombie().getType().name(), re.getDistance() / 32.0, re.getThreatScore()), x + 16, lineY);
            lineY += lineStep;
        }
    }
}

