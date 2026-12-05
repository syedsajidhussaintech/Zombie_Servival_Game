package com.zombiesurvival.dsa.graph;

import javafx.geometry.Point2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.paint.CycleMethod;

import java.util.*;

/**
 * GameMap represents the world environment and manages the underlying Navigation Graph.
 * It builds an adjacency graph of GraphNodes and GraphEdges for BFS and A* pathfinding.
 */
public class GameMap {
    public static final double TILE_SIZE = 64.0;

    public enum TileType {
        FLOOR(true, 1.0),
        WALL(false, Double.POSITIVE_INFINITY),
        CRATE(false, Double.POSITIVE_INFINITY),
        BARRICADE(false, Double.POSITIVE_INFINITY),
        ACID_POOL(true, 2.5), // High traversal cost for A*
        RUBBLE(true, 1.8),
        SPAWN_VENT(true, 1.0);

        private final boolean walkable;
        private final double cost;

        TileType(boolean walkable, double cost) {
            this.walkable = walkable;
            this.cost = cost;
        }

        public boolean isWalkable() { return walkable; }
        public double getCost() { return cost; }
    }

    private final int cols;
    private final int rows;
    private final TileType[][] tiles;
    private final GraphNode[][] nodes;
    private final List<Point2D> spawnPoints;
    private final List<Point2D> barrelPoints;
    private final List<Point2D> lootPoints;

    public GameMap(int cols, int rows) {
        this.cols = cols;
        this.rows = rows;
        this.tiles = new TileType[cols][rows];
        this.nodes = new GraphNode[cols][rows];
        this.spawnPoints = new ArrayList<>();
        this.barrelPoints = new ArrayList<>();
        this.lootPoints = new ArrayList<>();

        generateBunkerMap();
        buildNavGraph();
    }

    private void generateBunkerMap() {
        // Initialize with floor
        for (int x = 0; x < cols; x++) {
            for (int y = 0; y < rows; y++) {
                tiles[x][y] = TileType.FLOOR;
            }
        }

        // Perimeter walls
        for (int x = 0; x < cols; x++) {
            tiles[x][0] = TileType.WALL;
            tiles[x][rows - 1] = TileType.WALL;
        }
        for (int y = 0; y < rows; y++) {
            tiles[0][y] = TileType.WALL;
            tiles[cols - 1][y] = TileType.WALL;
        }

        // Build structured bunker rooms:
        // Room 1: North-West Armory (x: 2..14, y: 2..10)
        buildRoomWalls(2, 2, 14, 10, true, 8, 10); // door at bottom
        // Room 2: North-East Generator Room (x: 28..42, y: 2..11)
        buildRoomWalls(28, 2, 42, 11, true, 34, 11);
        // Room 3: South-West Bio-Lab (x: 2..15, y: 22..32)
        buildRoomWalls(2, 22, 15, 32, true, 15, 27); // door at right
        // Room 4: South-East Barracks (x: 27..42, y: 22..32)
        buildRoomWalls(27, 22, 42, 32, true, 27, 27); // door at left
        // Central Secure Vault / Control Hub (x: 18..26, y: 13..21)
        buildRoomWalls(18, 13, 26, 21, false, 0, 0);
        // Vault doors (North & South)
        tiles[22][13] = TileType.FLOOR;
        tiles[22][21] = TileType.FLOOR;

        // Obstacle Crates & Barricades inside corridors
        placeObstacleCluster(8, 15, 2, 3, TileType.CRATE);
        placeObstacleCluster(32, 16, 3, 2, TileType.CRATE);
        placeObstacleCluster(21, 6, 2, 2, TileType.BARRICADE);
        placeObstacleCluster(21, 28, 2, 2, TileType.BARRICADE);

        // Acid pools / Rubble (Demonstrates weighted A* avoiding high-cost terrain)
        placeTerrainHazard(12, 17, 3, 2, TileType.ACID_POOL);
        placeTerrainHazard(28, 18, 2, 3, TileType.RUBBLE);
        placeTerrainHazard(5, 26, 2, 2, TileType.ACID_POOL);

        // Spawn Vents / Breach points on borders and room corners
        registerSpawn(4, 4);
        registerSpawn(39, 4);
        registerSpawn(4, 29);
        registerSpawn(39, 29);
        registerSpawn(22, 3);
        registerSpawn(22, 31);
        registerSpawn(3, 16);
        registerSpawn(41, 16);

        // Explosive Barrel locations
        barrelPoints.add(toWorldCenter(10, 14));
        barrelPoints.add(toWorldCenter(34, 15));
        barrelPoints.add(toWorldCenter(20, 8));
        barrelPoints.add(toWorldCenter(24, 26));
        barrelPoints.add(toWorldCenter(7, 24));
        barrelPoints.add(toWorldCenter(36, 25));

        // Loot Crate locations
        lootPoints.add(toWorldCenter(5, 6));   // Armory loot
        lootPoints.add(toWorldCenter(35, 6));  // Generator loot
        lootPoints.add(toWorldCenter(6, 28));  // Bio lab loot
        lootPoints.add(toWorldCenter(35, 28)); // Barracks loot
        lootPoints.add(toWorldCenter(22, 17)); // Center vault cache
    }

    private void buildRoomWalls(int x1, int y1, int x2, int y2, boolean hasDoor, int doorX, int doorY) {
        for (int x = x1; x <= x2; x++) {
            tiles[x][y1] = TileType.WALL;
            tiles[x][y2] = TileType.WALL;
        }
        for (int y = y1; y <= y2; y++) {
            tiles[x1][y] = TileType.WALL;
            tiles[x2][y] = TileType.WALL;
        }
        if (hasDoor && doorX >= x1 && doorX <= x2 && doorY >= y1 && doorY <= y2) {
            tiles[doorX][doorY] = TileType.FLOOR;
        }
    }

    private void placeObstacleCluster(int startX, int startY, int w, int h, TileType type) {
        for (int x = startX; x < startX + w && x < cols - 1; x++) {
            for (int y = startY; y < startY + h && y < rows - 1; y++) {
                tiles[x][y] = type;
            }
        }
    }

    private void placeTerrainHazard(int startX, int startY, int w, int h, TileType type) {
        for (int x = startX; x < startX + w && x < cols - 1; x++) {
            for (int y = startY; y < startY + h && y < rows - 1; y++) {
                if (tiles[x][y] == TileType.FLOOR) {
                    tiles[x][y] = type;
                }
            }
        }
    }

    private void registerSpawn(int gx, int gy) {
        tiles[gx][gy] = TileType.SPAWN_VENT;
        spawnPoints.add(toWorldCenter(gx, gy));
    }

    /**
     * Constructs the Graph by connecting each walkable GraphNode to its 8 neighbors.
     */
    public void buildNavGraph() {
        for (int x = 0; x < cols; x++) {
            for (int y = 0; y < rows; y++) {
                boolean walkable = tiles[x][y].isWalkable();
                double wx = (x + 0.5) * TILE_SIZE;
                double wy = (y + 0.5) * TILE_SIZE;
                nodes[x][y] = new GraphNode(x, y, wx, wy, walkable);
                nodes[x][y].setTraversalCost(tiles[x][y].getCost());
            }
        }

        // Add 8-directional graph edges with obstacle corner-cutting safety
        int[][] directions = {
                {1, 0, 10}, {-1, 0, 10}, {0, 1, 10}, {0, -1, 10}, // Cardinal (cost 1.0)
                {1, 1, 14}, {-1, 1, 14}, {1, -1, 14}, {-1, -1, 14} // Diagonal (cost ~1.414)
        };

        for (int x = 0; x < cols; x++) {
            for (int y = 0; y < rows; y++) {
                GraphNode current = nodes[x][y];
                if (!current.isWalkable()) continue;

                for (int[] dir : directions) {
                    int nx = x + dir[0];
                    int ny = y + dir[1];

                    if (nx >= 0 && nx < cols && ny >= 0 && ny < rows) {
                        GraphNode neighbor = nodes[nx][ny];
                        if (neighbor.isWalkable()) {
                            // If diagonal, prevent cutting through diagonal walls
                            if (dir[0] != 0 && dir[1] != 0) {
                                if (!nodes[x + dir[0]][y].isWalkable() || !nodes[x][y + dir[1]].isWalkable()) {
                                    continue; // Block diagonal cut
                                }
                            }
                            double weight = dir[2] / 10.0;
                            current.addNeighbor(neighbor, weight);
                        }
                    }
                }
            }
        }
    }

    public void resetAllNodeSearchStates() {
        for (int x = 0; x < cols; x++) {
            for (int y = 0; y < rows; y++) {
                if (nodes[x][y] != null) {
                    nodes[x][y].resetSearchState();
                }
            }
        }
    }

    public GraphNode getNode(int gx, int gy) {
        if (gx < 0 || gx >= cols || gy < 0 || gy >= rows) return null;
        return nodes[gx][gy];
    }

    public GraphNode getNodeAtWorld(double wx, double wy) {
        int gx = (int) (wx / TILE_SIZE);
        int gy = (int) (wy / TILE_SIZE);
        return getNode(gx, gy);
    }

    public boolean isWalkableWorld(double wx, double wy, double radius) {
        // Test corner points around circle
        double[] offsets = {-radius, 0, radius};
        for (double ox : offsets) {
            for (double oy : offsets) {
                int gx = (int) ((wx + ox) / TILE_SIZE);
                int gy = (int) ((wy + oy) / TILE_SIZE);
                if (gx < 0 || gx >= cols || gy < 0 || gy >= rows) return false;
                if (!tiles[gx][gy].isWalkable()) return false;
            }
        }
        return true;
    }

    public Point2D toWorldCenter(int gx, int gy) {
        return new Point2D((gx + 0.5) * TILE_SIZE, (gy + 0.5) * TILE_SIZE);
    }

    public int getCols() { return cols; }
    public int getRows() { return rows; }
    public double getWorldWidth() { return cols * TILE_SIZE; }
    public double getWorldHeight() { return rows * TILE_SIZE; }
    public TileType getTile(int x, int y) { return (x>=0 && x<cols && y>=0 && y<rows) ? tiles[x][y] : TileType.WALL; }
    public List<Point2D> getSpawnPoints() { return spawnPoints; }
    public List<Point2D> getBarrelPoints() { return barrelPoints; }
    public List<Point2D> getLootPoints() { return lootPoints; }

    /**
     * Renders realistic industrial bunker floor, textured walls, crates, warning lines, and acid puddles.
     */
    public void render(GraphicsContext gc, double viewMinX, double viewMinY, double viewMaxX, double viewMaxY) {
        int startX = Math.max(0, (int) (viewMinX / TILE_SIZE) - 1);
        int endX = Math.min(cols - 1, (int) (viewMaxX / TILE_SIZE) + 1);
        int startY = Math.max(0, (int) (viewMinY / TILE_SIZE) - 1);
        int endY = Math.min(rows - 1, (int) (viewMaxY / TILE_SIZE) + 1);

        for (int x = startX; x <= endX; x++) {
            for (int y = startY; y <= endY; y++) {
                double rx = x * TILE_SIZE;
                double ry = y * TILE_SIZE;
                TileType type = tiles[x][y];

                // Base floor rendering with industrial concrete texture & grid seams
                gc.setFill(Color.web(( (x + y) % 2 == 0 ) ? "#1a1e24" : "#171a20"));
                gc.fillRect(rx, ry, TILE_SIZE, TILE_SIZE);

                // Subtle seam lines
                gc.setStroke(Color.web("#121418", 0.7));
                gc.setLineWidth(1.0);
                gc.strokeRect(rx, ry, TILE_SIZE, TILE_SIZE);

                switch (type) {
                    case WALL -> renderWallTile(gc, rx, ry, x, y);
                    case CRATE -> renderCrateTile(gc, rx, ry);
                    case BARRICADE -> renderBarricadeTile(gc, rx, ry);
                    case ACID_POOL -> renderAcidTile(gc, rx, ry);
                    case RUBBLE -> renderRubbleTile(gc, rx, ry);
                    case SPAWN_VENT -> renderVentTile(gc, rx, ry);
                    default -> {}
                }
            }
        }
    }

    private void renderWallTile(GraphicsContext gc, double x, double y, int gx, int gy) {
        // High-contrast reinforced bunker steel/concrete wall with bevel & rivet accents
        gc.setFill(Color.web("#0e1116"));
        gc.fillRect(x, y, TILE_SIZE, TILE_SIZE);

        // Top highlight
        gc.setFill(Color.web("#2b323d"));
        gc.fillRect(x, y, TILE_SIZE, 5);

        // Center plate
        gc.setFill(Color.web("#1c222b"));
        gc.fillRect(x + 4, y + 6, TILE_SIZE - 8, TILE_SIZE - 10);

        // Wall edge border
        gc.setStroke(Color.web("#3a4454"));
        gc.setLineWidth(1.5);
        gc.strokeRect(x + 3, y + 3, TILE_SIZE - 6, TILE_SIZE - 6);

        // Rivets in corners
        gc.setFill(Color.web("#505d73"));
        gc.fillOval(x + 6, y + 6, 3, 3);
        gc.fillOval(x + TILE_SIZE - 9, y + 6, 3, 3);
        gc.fillOval(x + 6, y + TILE_SIZE - 9, 3, 3);
        gc.fillOval(x + TILE_SIZE - 9, y + TILE_SIZE - 9, 3, 3);
    }

    private void renderCrateTile(GraphicsContext gc, double x, double y) {
        // Military supply crate with diagonal bracing & stencil
        gc.setFill(Color.web("#473822"));
        gc.fillRect(x + 4, y + 4, TILE_SIZE - 8, TILE_SIZE - 8);

        gc.setStroke(Color.web("#755e3b"));
        gc.setLineWidth(2.0);
        gc.strokeRect(x + 4, y + 4, TILE_SIZE - 8, TILE_SIZE - 8);

        // Diagonal braces
        gc.strokeLine(x + 6, y + 6, x + TILE_SIZE - 6, y + TILE_SIZE - 6);
        gc.strokeLine(x + TILE_SIZE - 6, y + 6, x + 6, y + TILE_SIZE - 6);

        // Corner metal brackets
        gc.setFill(Color.web("#2e2619"));
        gc.fillRect(x + 4, y + 4, 8, 8);
        gc.fillRect(x + TILE_SIZE - 12, y + 4, 8, 8);
        gc.fillRect(x + 4, y + TILE_SIZE - 12, 8, 8);
        gc.fillRect(x + TILE_SIZE - 12, y + TILE_SIZE - 12, 8, 8);
    }

    private void renderBarricadeTile(GraphicsContext gc, double x, double y) {
        // Sandbag / wooden barricade
        gc.setFill(Color.web("#36322b"));
        gc.fillRoundRect(x + 6, y + 10, TILE_SIZE - 12, TILE_SIZE - 20, 8, 8);

        gc.setStroke(Color.web("#5c5344"));
        gc.setLineWidth(2.0);
        gc.strokeRoundRect(x + 6, y + 10, TILE_SIZE - 12, TILE_SIZE - 20, 8, 8);

        // Barbed wire overlay
        gc.setStroke(Color.web("#808894", 0.7));
        gc.setLineWidth(1.5);
        gc.strokeLine(x + 8, y + 15, x + TILE_SIZE - 8, y + TILE_SIZE - 15);
        gc.strokeLine(x + 8, y + TILE_SIZE - 15, x + TILE_SIZE - 8, y + 15);
    }

    private void renderAcidTile(GraphicsContext gc, double x, double y) {
        // Glowing radioactive toxic puddle
        gc.setFill(Color.web("#142914"));
        gc.fillOval(x + 6, y + 6, TILE_SIZE - 12, TILE_SIZE - 12);

        gc.setFill(Color.web("#2bdc34", 0.45));
        gc.fillOval(x + 12, y + 12, TILE_SIZE - 24, TILE_SIZE - 24);

        gc.setFill(Color.web("#8aff73", 0.75));
        gc.fillOval(x + 22, y + 20, 8, 8);
        gc.fillOval(x + 36, y + 32, 6, 6);
    }

    private void renderRubbleTile(GraphicsContext gc, double x, double y) {
        // Debris / rubble
        gc.setFill(Color.web("#22252a"));
        gc.fillRect(x + 8, y + 8, 14, 12);
        gc.fillRect(x + 30, y + 18, 18, 14);
        gc.fillRect(x + 16, y + 36, 20, 16);
    }

    private void renderVentTile(GraphicsContext gc, double x, double y) {
        // Air vent / zombie breach grating
        gc.setFill(Color.web("#0a0c0e"));
        gc.fillRect(x + 8, y + 8, TILE_SIZE - 16, TILE_SIZE - 16);

        gc.setStroke(Color.web("#424e60"));
        gc.setLineWidth(2.0);
        for (int i = 14; i < TILE_SIZE - 10; i += 7) {
            gc.strokeLine(x + 10, y + i, x + TILE_SIZE - 10, y + i);
        }

        // Blood stains around the breach
        gc.setFill(Color.web("#780606", 0.65));
        gc.fillOval(x + 4, y + 4, 12, 10);
        gc.fillOval(x + TILE_SIZE - 18, y + TILE_SIZE - 16, 14, 12);
    }
}

