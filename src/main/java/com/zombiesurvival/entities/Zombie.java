package com.zombiesurvival.entities;

import com.zombiesurvival.dsa.graph.GameMap;
import com.zombiesurvival.dsa.graph.GraphNode;
import com.zombiesurvival.dsa.pathfinding.AStarPathfinder;
import javafx.geometry.Point2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.List;

/**
 * Intelligent Zombie entity.
 * Uses BFS for noise/alert responsiveness and A* for obstacle-avoiding navigation.
 * Renders distinct procedural visuals and animations for each ZombieType.
 */
public class Zombie extends Entity {

    public enum AIState {
        IDLE,
        WANDER,
        INVESTIGATING_SOUND,
        CHASE,
        ATTACKING
    }

    private final ZombieType type;
    private AIState state;
    private Point2D soundInvestigationTarget;

    // A* Pathfinding navigation
    private List<Point2D> path;
    private int pathIndex;
    private double pathRecalcCooldown;

    // Combat & Animation
    private double attackCooldown;
    private double rangedAttackCooldown;
    private double hitFlashTimer;
    private double walkCycle;
    private double attackLunge;

    // Spitter projectile trigger flag
    private boolean spitRequested;
    private Point2D spitTarget;

    public Zombie(double x, double y, ZombieType type) {
        super(x, y, type.getRadius(), type.getMaxHealth());
        this.type = type;
        this.state = AIState.IDLE;
        this.path = new ArrayList<>();
        this.pathIndex = 0;
        this.pathRecalcCooldown = Math.random() * 0.3; // Stagger initial paths
        this.attackCooldown = 0.0;
        this.rangedAttackCooldown = 1.5 + Math.random();
        this.hitFlashTimer = 0.0;
        this.walkCycle = Math.random() * 10.0;
        this.attackLunge = 0.0;
        this.spitRequested = false;
    }

    public void alertToSound(Point2D soundPos) {
        if (state != AIState.CHASE) {
            this.state = AIState.INVESTIGATING_SOUND;
            this.soundInvestigationTarget = soundPos;
            this.path.clear();
            this.pathIndex = 0;
            this.pathRecalcCooldown = 0.0; // Recalculate A* towards sound immediately
        }
    }

    public boolean isAlerted() {
        return state == AIState.CHASE || state == AIState.INVESTIGATING_SOUND;
    }

    public void updateAI(double deltaTime, Player player, GameMap map) {
        if (!alive) return;

        walkCycle += deltaTime * (type == ZombieType.RUNNER ? 14.0 : 7.0);

        if (hitFlashTimer > 0) hitFlashTimer -= deltaTime;
        if (attackCooldown > 0) attackCooldown -= deltaTime;
        if (rangedAttackCooldown > 0) rangedAttackCooldown -= deltaTime;
        if (attackLunge > 0) attackLunge = Math.max(0, attackLunge - deltaTime * 40.0);

        double distToPlayer = distanceTo(player);

        // Player Detection & State Switching
        if (distToPlayer < 700.0) {
            // Check direct line of sight
            boolean canSeePlayer = AStarPathfinder.hasLineOfSight(map, getPosition(), player.getPosition());
            if (canSeePlayer || distToPlayer < 240.0) {
                state = AIState.CHASE;
            }
        }

        switch (state) {
            case IDLE -> {
                vx *= 0.8;
                vy *= 0.8;
                if (Math.random() < 0.01) {
                    state = AIState.WANDER;
                }
            }

            case WANDER -> {
                // Slow restless wandering
                angle += (Math.random() - 0.5) * 0.4;
                double wanderSpeed = type.getBaseSpeed() * 0.35;
                vx = Math.cos(angle) * wanderSpeed;
                vy = Math.sin(angle) * wanderSpeed;
                if (Math.random() < 0.015) state = AIState.IDLE;
            }

            case INVESTIGATING_SOUND -> {
                if (soundInvestigationTarget != null) {
                    navigateToward(deltaTime, soundInvestigationTarget, map, false);
                    if (distanceTo(soundInvestigationTarget.getX(), soundInvestigationTarget.getY()) < 40.0) {
                        state = AIState.WANDER;
                        soundInvestigationTarget = null;
                    }
                }
            }

            case CHASE -> {
                // Spitter special AI: Stays at distance and fires acid projectiles
                if (type == ZombieType.SPITTER && distToPlayer < 380.0 && distToPlayer > 180.0) {
                    angle = angleTo(player.getX(), player.getY());
                    vx *= 0.7;
                    vy *= 0.7;
                    if (rangedAttackCooldown <= 0 && AStarPathfinder.hasLineOfSight(map, getPosition(), player.getPosition())) {
                        spitRequested = true;
                        spitTarget = player.getPosition();
                        rangedAttackCooldown = 2.4;
                        attackLunge = 8.0;
                    }
                } else {
                    navigateToward(deltaTime, player.getPosition(), map, true);
                }

                // Melee Attack Range Check
                double attackReach = radius + player.getRadius() + 10.0;
                if (distToPlayer <= attackReach && attackCooldown <= 0) {
                    performMeleeAttack(player);
                }
            }
        }

        // Apply velocity with smooth integration
        x += vx * deltaTime;
        y += vy * deltaTime;
    }

    private void navigateToward(double deltaTime, Point2D targetPos, GameMap map, boolean isPlayer) {
        pathRecalcCooldown -= deltaTime;

        // Recalculate A* path periodically or when reached target
        if (pathRecalcCooldown <= 0 || path.isEmpty()) {
            GraphNode startNode = map.getNodeAtWorld(x, y);
            GraphNode goalNode = map.getNodeAtWorld(targetPos.getX(), targetPos.getY());

            if (startNode != null && goalNode != null) {
                // If direct unobstructed line of sight exists, skip A* grid nodes and sprint straight
                if (AStarPathfinder.hasLineOfSight(map, getPosition(), targetPos)) {
                    path.clear();
                    path.add(targetPos);
                    pathIndex = 0;
                } else {
                    path = AStarPathfinder.findPath(map, startNode, goalNode);
                    pathIndex = 0;
                }
            }
            // Dynamic path recalc period based on distance
            double dist = distanceTo(targetPos.getX(), targetPos.getY());
            pathRecalcCooldown = Math.max(0.25, Math.min(0.9, dist / 800.0));
        }

        // Follow waypoints in path
        if (path != null && pathIndex < path.size()) {
            Point2D currentWaypoint = path.get(pathIndex);
            double distToWaypoint = distanceTo(currentWaypoint.getX(), currentWaypoint.getY());

            if (distToWaypoint < 24.0) {
                pathIndex++;
                if (pathIndex < path.size()) {
                    currentWaypoint = path.get(pathIndex);
                }
            }

            double targetAngle = angleTo(currentWaypoint.getX(), currentWaypoint.getY());
            // Smooth angular rotation (lerp)
            angle = rotateToward(angle, targetAngle, 10.0 * deltaTime);

            double speed = type.getBaseSpeed();
            vx = Math.cos(angle) * speed;
            vy = Math.sin(angle) * speed;
        }
    }

    private double rotateToward(double current, double target, double maxStep) {
        double diff = (target - current) % (Math.PI * 2);
        if (diff < -Math.PI) diff += Math.PI * 2;
        if (diff > Math.PI) diff -= Math.PI * 2;
        if (Math.abs(diff) <= maxStep) return target;
        return current + Math.signum(diff) * maxStep;
    }

    private void performMeleeAttack(Player player) {
        attackCooldown = (type == ZombieType.RUNNER ? 0.65 : 1.1);
        attackLunge = 12.0;
        player.takeDamage(type.getAttackDamage());
    }

    @Override
    public void takeDamage(double amount) {
        super.takeDamage(amount);
        hitFlashTimer = 0.12;
        if (state != AIState.CHASE) {
            state = AIState.CHASE;
        }
    }

    @Override
    public void update(double deltaTime) {
        // Handled in updateAI
    }

    @Override
    public void render(GraphicsContext gc) {
        gc.save();
        gc.translate(x, y);

        // Health Bar rendered above zombie if damaged
        if (health < maxHealth && alive) {
            renderHealthBar(gc);
        }

        gc.rotate(Math.toDegrees(angle));

        double drawX = attackLunge;

        // Shadow under zombie
        gc.setFill(Color.color(0, 0, 0, 0.4));
        gc.fillOval(-radius - 2, -radius - 1, (radius + 2) * 2, (radius + 1) * 2);

        // Hit flash or base color
        Color bodyColor = (hitFlashTimer > 0) ? Color.WHITE : type.getPrimaryColor();

        // Shambling sway
        double sway = Math.sin(walkCycle) * 3.5;

        switch (type) {
            case WALKER -> renderWalker(gc, bodyColor, drawX, sway);
            case RUNNER -> renderRunner(gc, bodyColor, drawX, sway);
            case BRUTE -> renderBrute(gc, bodyColor, drawX, sway);
            case SPITTER -> renderSpitter(gc, bodyColor, drawX, sway);
            case BOSS -> renderBoss(gc, bodyColor, drawX, sway);
        }

        gc.restore();
    }

    private void renderHealthBar(GraphicsContext gc) {
        double barW = radius * 2.2;
        double barH = 4.0;
        double barX = -barW / 2;
        double barY = -radius - 12;

        gc.setFill(Color.web("#1c1c1c", 0.8));
        gc.fillRect(barX - 1, barY - 1, barW + 2, barH + 2);

        double pct = health / maxHealth;
        Color hpColor = (pct > 0.5) ? Color.web("#22c55e") : (pct > 0.25 ? Color.web("#eab308") : Color.web("#ef4444"));
        gc.setFill(hpColor);
        gc.fillRect(barX, barY, barW * pct, barH);
    }

    private void renderWalker(GraphicsContext gc, Color col, double drawX, double sway) {
        // Arms outstretched
        gc.setFill(Color.web("#38533d"));
        gc.fillOval(drawX + 8, -radius + sway, 14, 5);
        gc.fillOval(drawX + 8, radius - 5 - sway, 14, 5);

        // Body / Torso (rotted clothes)
        gc.setFill(col);
        gc.fillOval(-radius + drawX, -radius, radius * 2, radius * 2);

        // Blood stains
        gc.setFill(Color.web("#800a0a", 0.8));
        gc.fillOval(-radius + 5 + drawX, -radius + 4, 6, 8);

        // Head
        gc.setFill(Color.web("#5c7d60"));
        gc.fillOval(-radius + 6 + drawX, -radius + 5, 13, 13);
    }

    private void renderRunner(GraphicsContext gc, Color col, double drawX, double sway) {
        // Aggressive forward-leaning lunging runner
        gc.setFill(Color.web("#7a1c1c"));
        gc.fillOval(drawX + 10, -radius + sway * 1.5, 16, 4);
        gc.fillOval(drawX + 10, radius - 4 - sway * 1.5, 16, 4);

        // Lean torso
        gc.setFill(col);
        gc.fillOval(-radius + drawX, -radius, radius * 2, radius * 2);

        // Glowing feral red eyes
        gc.setFill(Color.web("#ff1a1a"));
        gc.fillOval(drawX + 5, -3, 3, 3);
        gc.fillOval(drawX + 5, 1, 3, 3);
    }

    private void renderBrute(GraphicsContext gc, Color col, double drawX, double sway) {
        // Giant muscular armored brute
        gc.setFill(Color.web("#242b36"));
        // Heavy fists
        gc.fillOval(drawX + 14, -radius - 4, 14, 12);
        gc.fillOval(drawX + 14, radius - 8, 14, 12);

        // Massive torso
        gc.setFill(col);
        gc.fillOval(-radius + drawX, -radius, radius * 2, radius * 2);

        // Armor metal plates on back
        gc.setFill(Color.web("#141921"));
        gc.fillRect(-radius + 4 + drawX, -radius + 6, 12, radius * 2 - 12);

        // Spikes on shoulders
        gc.setFill(Color.web("#8f9bad"));
        gc.fillPolygon(new double[]{drawX - 2, drawX + 4, drawX + 2}, new double[]{-radius, -radius - 6, -radius}, 3);
        gc.fillPolygon(new double[]{drawX - 2, drawX + 4, drawX + 2}, new double[]{radius, radius + 6, radius}, 3);
    }

    private void renderSpitter(GraphicsContext gc, Color col, double drawX, double sway) {
        // Spitter with glowing acidic pustules
        gc.setFill(col);
        gc.fillOval(-radius + drawX, -radius, radius * 2, radius * 2);

        // Glowing acid glands
        gc.setFill(Color.web("#39e639", 0.9));
        gc.fillOval(drawX + 2, -6, 9, 12);

        gc.setFill(Color.web("#adff2f", 0.75));
        gc.fillOval(drawX + 4, -4, 5, 7);
    }

    private void renderBoss(GraphicsContext gc, Color col, double drawX, double sway) {
        // Huge Nemesis Boss
        gc.setFill(Color.web("#3d0b0b"));
        gc.fillOval(drawX + 18, -radius - 2, 18, 14);
        gc.fillOval(drawX + 18, radius - 12, 18, 14);

        // Colossal body
        gc.setFill(col);
        gc.fillOval(-radius + drawX, -radius, radius * 2, radius * 2);

        // Spikes across spine
        gc.setFill(Color.web("#942020"));
        for (int i = -14; i <= 14; i += 7) {
            gc.fillOval(-radius + 6 + drawX, i, 8, 5);
        }

        // Menacing glowing crimson eyes
        gc.setFill(Color.web("#ff0000"));
        gc.fillOval(drawX + 12, -6, 5, 4);
        gc.fillOval(drawX + 12, 2, 5, 4);
    }

    public boolean consumeSpitRequest() {
        if (spitRequested) {
            spitRequested = false;
            return true;
        }
        return false;
    }

    public Point2D getSpitTarget() { return spitTarget; }
    public ZombieType getType() { return type; }
    public AIState getState() { return state; }
    public List<Point2D> getCurrentPath() { return path; }
}

