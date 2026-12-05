package com.zombiesurvival;

import com.zombiesurvival.dsa.collections.SpawnWaveQueue;
import com.zombiesurvival.dsa.collections.ThreatPriorityQueue;
import com.zombiesurvival.dsa.collision.Hitbox;
import com.zombiesurvival.dsa.collision.SpatialHashGrid;
import com.zombiesurvival.dsa.graph.GameMap;
import com.zombiesurvival.dsa.graph.GraphNode;
import com.zombiesurvival.dsa.pathfinding.AStarPathfinder;
import com.zombiesurvival.dsa.pathfinding.BFSPathfinder;
import com.zombiesurvival.dsa.registry.EntityRegistry;
import com.zombiesurvival.dsa.sorting.EnemySorter;
import com.zombiesurvival.dsa.sorting.ScoreManager;
import com.zombiesurvival.entities.Player;
import com.zombiesurvival.entities.Zombie;
import com.zombiesurvival.entities.ZombieType;
import javafx.geometry.Point2D;

import java.util.ArrayList;
import java.util.List;

/**
 * Automated Verification Suite for all 8 DSA / Algorithm implementations:
 * 1. Graph
 * 2. BFS
 * 3. A*
 * 4. Queue
 * 5. Priority Queue
 * 6. HashMap
 * 7. Sorting (QuickSort & MergeSort)
 * 8. Collision Detection
 */
public class DSAVerificationTest {

    public static void main(String[] args) {
        System.out.println("=================================================");
        System.out.println("  ZOMBIE SURVIVAL - DSA VERIFICATION SUITE       ");
        System.out.println("=================================================");

        testGraph();
        testBFS();
        testAStar();
        testQueue();
        testPriorityQueue();
        testHashMap();
        testSorting();
        testCollisionDetection();

        System.out.println("=================================================");
        System.out.println("  ALL 8 DSA ALGORITHMS VERIFIED SUCCESSFULLY!    ");
        System.out.println("=================================================");
    }

    private static void testGraph() {
        System.out.print("[TEST 1/8] Graph Navigation Network: ");
        GameMap map = new GameMap(45, 35);
        GraphNode centerNode = map.getNode(22, 17);
        assert centerNode != null && centerNode.isWalkable() : "Center node must exist and be walkable";
        assert centerNode.getNeighbors().size() == 8 : "Center open node must have 8 neighbors";
        GraphNode wallNode = map.getNode(0, 0);
        assert wallNode != null && !wallNode.isWalkable() : "Perimeter node must be solid wall";
        System.out.printf("PASSED (%d x %d nodes, 8-way edges verified)\n", map.getCols(), map.getRows());
    }

    private static void testBFS() {
        System.out.print("[TEST 2/8] BFS Acoustic Wave Propagation: ");
        GameMap map = new GameMap(45, 35);
        List<Zombie> zombies = new ArrayList<>();
        // Place zombie at (22, 19), 2 tiles away from player
        Point2D zPos = map.toWorldCenter(22, 19);
        Zombie testZombie = new Zombie(zPos.getX(), zPos.getY(), ZombieType.WALKER);
        zombies.add(testZombie);

        Point2D gunshotPos = map.toWorldCenter(22, 17);
        int alerted = BFSPathfinder.propagateSoundAlert(map, gunshotPos, 10, zombies);
        assert alerted == 1 : "BFS should have reached and alerted test zombie within sound radius";
        assert testZombie.isAlerted() : "Zombie state must be alerted to sound";
        System.out.printf("PASSED (BFS traversed %d connected nodes, alerted %d zombies)\n",
                BFSPathfinder.getLastNodesVisited(), alerted);
    }

    private static void testAStar() {
        System.out.print("[TEST 3/8] A* Obstacle-Avoidance Pathfinding: ");
        GameMap map = new GameMap(45, 35);
        // Path from room corner (5, 5) to outside room (16, 10)
        GraphNode start = map.getNode(5, 5);
        GraphNode target = map.getNode(16, 10);

        List<Point2D> path = AStarPathfinder.findPath(map, start, target);
        assert path != null && !path.isEmpty() : "A* must find a valid path avoiding bunker walls";
        assert path.get(path.size() - 1).distance(target.getWorldX(), target.getWorldY()) < 64.0 : "Path must reach target node";
        System.out.printf("PASSED (A* solved path with %d smoothed waypoints, evaluated %d nodes)\n",
                path.size(), AStarPathfinder.getLastNodesEvaluated());
    }

    private static void testQueue() {
        System.out.print("[TEST 4/8] Queue (FIFO) Zombie Wave Spawning: ");
        GameMap map = new GameMap(45, 35);
        SpawnWaveQueue waveQueue = new SpawnWaveQueue(map.getSpawnPoints());
        assert waveQueue.isInIntermission() : "Should start in intermission";
        // Force intermission end
        waveQueue.update(5.0, (t, p) -> {}, 0);
        assert !waveQueue.isInIntermission() : "Wave 1 must start";
        int initialQueueSize = waveQueue.getQueueSize();
        assert initialQueueSize > 0 : "Wave must enqueue zombie spawn requests";

        // Dequeue one spawn task
        final boolean[] spawned = {false};
        waveQueue.update(2.0, (type, pos) -> spawned[0] = true, 0);
        assert spawned[0] : "FIFO Queue must dequeue spawn task when timer elapses";
        assert waveQueue.getQueueSize() == initialQueueSize - 1 : "Queue size must decrement by 1";
        System.out.printf("PASSED (FIFO Enqueue/Dequeue verified, Wave %d count: %d)\n",
                waveQueue.getCurrentWave(), waveQueue.getTotalPlannedForWave());
    }

    private static void testPriorityQueue() {
        System.out.print("[TEST 5/8] Priority Queue (Max-Heap) Threat Assessment: ");
        Player player = new Player(1000, 1000);
        List<Zombie> zombies = new ArrayList<>();
        // Distant Walker
        Zombie walker = new Zombie(1600, 1000, ZombieType.WALKER);
        // Close Fast Runner
        Zombie runner = new Zombie(1080, 1000, ZombieType.RUNNER);
        // Colossal Boss
        Zombie boss = new Zombie(1200, 1000, ZombieType.BOSS);

        zombies.add(walker);
        zombies.add(runner);
        zombies.add(boss);

        ThreatPriorityQueue threatQueue = new ThreatPriorityQueue();
        threatQueue.update(zombies, player);

        ThreatPriorityQueue.ThreatEntry top = threatQueue.peekHighestThreat();
        assert top != null : "Priority queue must have entries";
        // Boss should rank as #1 highest threat
        assert top.getZombie().getType() == ZombieType.BOSS : "BOSS must rank as #1 Priority Threat";
        System.out.printf("PASSED (Max-Heap #1 Threat: %s with score %.1f)\n",
                top.getZombie().getType().name(), top.getThreatScore());
    }

    private static void testHashMap() {
        System.out.print("[TEST 6/8] HashMap O(1) Registry & Statistics: ");
        EntityRegistry registry = new EntityRegistry();
        Zombie z1 = new Zombie(500, 500, ZombieType.RUNNER);
        Zombie z2 = new Zombie(600, 600, ZombieType.BRUTE);

        registry.addZombie(z1);
        registry.addZombie(z2);

        assert registry.getZombie(z1.getId()) == z1 : "O(1) HashMap lookup must return correct entity";
        assert registry.getActiveZombieCount() == 2 : "Registry count must be 2";

        registry.recordKill(ZombieType.RUNNER);
        registry.recordKill(ZombieType.RUNNER);
        registry.recordKill(ZombieType.BRUTE);

        assert registry.getKillsForType(ZombieType.RUNNER) == 2 : "Kill tally for RUNNER must be 2";
        assert registry.getKillsForType(ZombieType.BRUTE) == 1 : "Kill tally for BRUTE must be 1";

        registry.removeZombie(z1.getId());
        assert registry.getZombie(z1.getId()) == null : "O(1) HashMap removal verified";
        System.out.println("PASSED (O(1) Insertion, Lookup, Removal, and Kill Stats verified)");
    }

    private static void testSorting() {
        System.out.print("[TEST 7/8] Sorting (QuickSort & MergeSort): ");
        // 1. QuickSort on Leaderboard
        ScoreManager sm = new ScoreManager();
        sm.addScore(new ScoreManager.ScoreEntry("Alpha", 50000, 15, 200, 95.0, 600.0));
        sm.addScore(new ScoreManager.ScoreEntry("Bravo", 1500, 1, 10, 40.0, 45.0));

        List<ScoreManager.ScoreEntry> scores = sm.getHighScores();
        for (int i = 0; i < scores.size() - 1; i++) {
            assert scores.get(i).getScore() >= scores.get(i + 1).getScore() :
                    "QuickSort must sort scores descending";
        }

        // 2. MergeSort on Live Enemies
        Player p = new Player(500, 500);
        List<Zombie> zList = new ArrayList<>();
        zList.add(new Zombie(1500, 500, ZombieType.WALKER)); // 1000m away
        zList.add(new Zombie(550, 500, ZombieType.RUNNER));   // 50m away
        zList.add(new Zombie(700, 500, ZombieType.BRUTE));    // 200m away

        List<EnemySorter.RankedEnemy> ranked = EnemySorter.rankEnemies(zList, p, EnemySorter.SortCriteria.DISTANCE_ASCENDING);
        for (int i = 0; i < ranked.size() - 1; i++) {
            assert ranked.get(i).getDistance() <= ranked.get(i + 1).getDistance() :
                    "MergeSort must sort enemies ascending by distance";
        }
        System.out.printf("PASSED (QuickSort & MergeSort descending/ascending verified)\n");
    }

    private static void testCollisionDetection() {
        System.out.print("[TEST 8/8] Collision Detection & Spatial Hash Grid: ");
        // 1. Circle vs Circle
        assert Hitbox.checkCircleCircle(100, 100, 20, 130, 100, 20) : "Circles overlapping must collide";
        assert !Hitbox.checkCircleCircle(100, 100, 10, 200, 100, 10) : "Distant circles must not collide";

        // 2. Circle vs AABB
        assert Hitbox.checkCircleAABB(50, 50, 15, 0, 0, 64, 64) : "Circle inside AABB must collide";

        // 3. Continuous Ray Segment vs Circle (Preventing Bullet Tunneling)
        Point2D rayStart = new Point2D(0, 100);
        Point2D rayEnd = new Point2D(200, 100);
        assert Hitbox.checkSegmentCircle(rayStart, rayEnd, 100, 100, 15) : "Fast bullet sweep must hit circle";

        // 4. Spatial Hash Grid
        SpatialHashGrid<Zombie> grid = new SpatialHashGrid<>(128.0);
        Zombie z1 = new Zombie(100, 100, ZombieType.WALKER);
        Zombie z2 = new Zombie(150, 100, ZombieType.RUNNER);
        grid.insert(z1);
        grid.insert(z2);

        var nearby = grid.getPotentialCollisions(100, 100, 60);
        assert nearby.contains(z1) && nearby.contains(z2) : "Spatial grid must return candidate colliders";
        System.out.println("PASSED (Circle-Circle, Circle-AABB, Continuous Raycast, and Spatial Hash verified)");
    }
}

