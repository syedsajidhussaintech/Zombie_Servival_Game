package com.zombiesurvival.engine;

import com.zombiesurvival.dsa.collections.SpawnWaveQueue;
import com.zombiesurvival.dsa.collections.ThreatPriorityQueue;
import com.zombiesurvival.dsa.collision.CollisionSystem;
import com.zombiesurvival.dsa.graph.GameMap;
import com.zombiesurvival.dsa.pathfinding.BFSPathfinder;
import com.zombiesurvival.dsa.registry.EntityRegistry;
import com.zombiesurvival.dsa.sorting.ScoreManager;
import com.zombiesurvival.entities.*;
import com.zombiesurvival.ui.DSAInspectorOverlay;
import com.zombiesurvival.ui.HUD;
import com.zombiesurvival.ui.Minimap;
import com.zombiesurvival.ui.ScoreboardOverlay;
import com.zombiesurvival.weapons.Weapon;
import javafx.animation.AnimationTimer;
import javafx.geometry.Point2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.paint.CycleMethod;

import java.util.Iterator;
import java.util.Random;

/**
 * Core Game Engine:
 * Coordinates game loop (60 FPS AnimationTimer), state management, input handling,
 * audio synthesis, particle physics, DSA algorithms, and atmospheric lighting.
 */
public class GameEngine {

    public enum GameState {
        PLAYING,
        PAUSED,
        GAME_OVER
    }

    private final Canvas canvas;
    private final GraphicsContext gc;
    private final InputManager inputManager;
    private final SoundSystem soundSystem;
    private final ParticleSystem particleSystem;
    private final CollisionSystem collisionSystem;
    private final ScoreManager scoreManager;
    private final HUD hud;
    private final Minimap minimap;
    private final DSAInspectorOverlay dsaOverlay;
    private final ScoreboardOverlay scoreboardOverlay;
    private final Random random;

    // World & Systems
    private GameMap gameMap;
    private Player player;
    private EntityRegistry registry;
    private SpawnWaveQueue waveQueue;
    private ThreatPriorityQueue threatPriorityQueue;
    private Camera2D camera;

    private GameState state;
    private double survivalTime;
    private long lastNanoTime;
    private AnimationTimer loopTimer;

    public GameEngine(Canvas canvas, InputManager inputManager) {
        this.canvas = canvas;
        this.gc = canvas.getGraphicsContext2D();
        this.inputManager = inputManager;
        this.soundSystem = new SoundSystem();
        this.particleSystem = new ParticleSystem();
        this.collisionSystem = new CollisionSystem();
        this.scoreManager = new ScoreManager();
        this.hud = new HUD();
        this.minimap = new Minimap();
        this.dsaOverlay = new DSAInspectorOverlay();
        this.scoreboardOverlay = new ScoreboardOverlay();
        this.random = new Random();

        initGameWorld();
    }

    public void initGameWorld() {
        this.state = GameState.PLAYING;
        this.survivalTime = 0.0;

        // 1. Initialize Map (45x35 tiles = 2880 x 2240 world)
        this.gameMap = new GameMap(45, 35);

        // 2. Initialize Player at safe central bunker corridor (Tile 22, 17)
        Point2D playerStart = gameMap.toWorldCenter(22, 17);
        this.player = new Player(playerStart.getX(), playerStart.getY());

        // 3. Initialize Camera
        this.camera = new Camera2D(player.getX(), player.getY(), canvas.getWidth(), canvas.getHeight());

        // 4. Initialize Entity Registry & Data Structures
        this.registry = new EntityRegistry();

        // Populate initial map explosive barrels
        for (Point2D bp : gameMap.getBarrelPoints()) {
            registry.addBarrel(new ExplosiveBarrel(bp.getX(), bp.getY()));
        }

        // Populate initial loot crates
        for (Point2D lp : gameMap.getLootPoints()) {
            LootCrate.LootType lt = (random.nextBoolean()) ? LootCrate.LootType.AMMO : LootCrate.LootType.MEDKIT;
            registry.addLootCrate(new LootCrate(lp.getX(), lp.getY(), lt));
        }

        // 5. Initialize Wave Spawn Queue & Threat Priority Queue
        this.waveQueue = new SpawnWaveQueue(gameMap.getSpawnPoints());
        this.threatPriorityQueue = new ThreatPriorityQueue();
    }

    public void start() {
        lastNanoTime = System.nanoTime();
        loopTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                double deltaTime = (now - lastNanoTime) / 1_000_000_000.0;
                lastNanoTime = now;

                // Cap deltaTime to prevent spiraling after pauses
                if (deltaTime > 0.05) deltaTime = 0.05;

                update(deltaTime);
                render();
            }
        };
        loopTimer.start();
    }

    public void stop() {
        if (loopTimer != null) {
            loopTimer.stop();
        }
    }

    private void update(double deltaTime) {
        // Toggle Controls
        if (inputManager.consumePauseToggle()) {
            if (state == GameState.PLAYING) state = GameState.PAUSED;
            else if (state == GameState.PAUSED) state = GameState.PLAYING;
        }

        if (inputManager.consumeDebugToggle()) {
            dsaOverlay.toggle();
        }

        if (inputManager.consumeFlashlightToggle()) {
            player.toggleFlashlight();
        }

        if (inputManager.consumeLaserToggle()) {
            player.toggleLaserSight();
        }

        if (state == GameState.GAME_OVER) {
            if (inputManager.consumeDash()) { // Space or Enter redeploys
                initGameWorld();
            }
            return;
        }

        if (state == GameState.PAUSED) {
            return;
        }

        survivalTime += deltaTime;

        // 1. Player Input & Aiming
        Point2D moveVec = inputManager.getMovementVector();
        boolean isSprinting = inputManager.isSprinting() && player.getStamina() > 0;
        player.setSprinting(isSprinting);

        double speed = isSprinting ? 285.0 : 175.0;
        player.setVx(moveVec.getX() * speed);
        player.setVy(moveVec.getY() * speed);

        // Aiming angle towards mouse cursor in world space
        Point2D mouseWorld = camera.screenToWorld(inputManager.getMouseScreenX(), inputManager.getMouseScreenY());
        player.setAngle(player.angleTo(mouseWorld.getX(), mouseWorld.getY()));

        // Dash handling
        if (inputManager.consumeDash()) {
            player.triggerDash(moveVec.getX(), moveVec.getY());
        }

        // Weapon Slot Switching (1, 2, 3, 4)
        int slot = inputManager.consumeWeaponSlot();
        if (slot >= 0) {
            player.switchWeapon(slot);
        }

        // Reload
        if (inputManager.consumeReload()) {
            Weapon w = player.getActiveWeapon();
            if (w != null && !w.isReloading() && w.getAmmoInClip() < w.getType().getClipSize()) {
                w.startReload();
                soundSystem.playReload();
            }
        }

        // Firing Weapons
        if (inputManager.isShooting()) {
            handlePlayerFiring();
        }

        // 2. Update Entities
        player.update(deltaTime);

        // Update Projectiles
        Iterator<Bullet> bulletIter = registry.getBullets().iterator();
        while (bulletIter.hasNext()) {
            Bullet b = bulletIter.next();
            b.update(deltaTime);
            if (!b.isAlive()) {
                bulletIter.remove();
            }
        }

        // Update Explosive Barrels & Pickups
        for (ExplosiveBarrel barrel : registry.getBarrels()) {
            barrel.update(deltaTime);
        }
        for (LootCrate crate : registry.getLootCrates()) {
            crate.update(deltaTime);
        }

        // 3. Update Wave Spawning Queue
        waveQueue.update(deltaTime, (type, pos) -> {
            Zombie z = new Zombie(pos.getX(), pos.getY(), type);
            registry.addZombie(z);
            particleSystem.spawnSmoke(pos.getX(), pos.getY());
        }, registry.getActiveZombieCount());

        // 4. Update Zombies AI (BFS + A*)
        for (Zombie z : registry.getZombies()) {
            if (z.isAlive()) {
                z.updateAI(deltaTime, player, gameMap);

                // Check Spitter ranged acid attack trigger
                if (z.consumeSpitRequest()) {
                    Point2D target = z.getSpitTarget();
                    double spitAngle = z.angleTo(target.getX(), target.getY());
                    double spitSpeed = 360.0;
                    double vx = Math.cos(spitAngle) * spitSpeed;
                    double vy = Math.sin(spitAngle) * spitSpeed;
                    registry.addBullet(new Bullet(z.getX(), z.getY(), vx, vy, 22.0, false, true, 1.4));
                    particleSystem.spawnAcidSplatter(z.getX(), z.getY());
                }
            }
        }

        // Remove dead zombies
        Iterator<Zombie> zombieIter = registry.getZombies().iterator();
        while (zombieIter.hasNext()) {
            Zombie z = zombieIter.next();
            if (!z.isAlive()) {
                zombieIter.remove();
            }
        }

        // 5. Update Threat Priority Queue (Max-Heap Evaluation)
        threatPriorityQueue.update(registry.getZombieList(), player);

        // 6. Resolve Collisions via Spatial Hashing
        collisionSystem.updateAndResolve(player, registry, gameMap, particleSystem, soundSystem, deltaTime);

        // 7. Update Particles & Camera
        particleSystem.update(deltaTime);
        minimap.update(deltaTime);
        camera.update(player.getX(), player.getY(), gameMap.getWorldWidth(), gameMap.getWorldHeight(), deltaTime);

        // 8. Check Game Over
        if (!player.isAlive()) {
            state = GameState.GAME_OVER;
            scoreManager.addScore(new ScoreManager.ScoreEntry(
                    "Operator-One", player.getScore(), waveQueue.getCurrentWave(),
                    player.getKills(), player.getAccuracy(), survivalTime
            ));
        }
    }

    private void handlePlayerFiring() {
        Weapon weapon = player.getActiveWeapon();
        if (weapon != null && weapon.canFire()) {
            weapon.fire();
            player.triggerMuzzleFlash();
            soundSystem.playGunshot(weapon.getType());
            particleSystem.spawnSmoke(player.getX(), player.getY());
            particleSystem.spawnShellCasing(player.getX(), player.getY(), player.getAngle());

            // Add procedural screen shake
            double shake = switch (weapon.getType()) {
                case PISTOL -> 2.5;
                case SHOTGUN -> 8.0;
                case ASSAULT_RIFLE -> 3.2;
                case GRENADE_LAUNCHER -> 14.0;
            };
            camera.addShake(shake);

            // Spawn Projectile(s)
            int pellets = weapon.getType().getPelletsPerShot();
            for (int i = 0; i < pellets; i++) {
                double spread = (random.nextDouble() - 0.5) * weapon.getType().getBulletSpread();
                double fireAngle = player.getAngle() + spread;
                double speed = weapon.getType().getBulletSpeed();
                double vx = Math.cos(fireAngle) * speed;
                double vy = Math.sin(fireAngle) * speed;

                double spawnX = player.getX() + Math.cos(player.getAngle()) * 26.0;
                double spawnY = player.getY() + Math.sin(player.getAngle()) * 26.0;

                boolean explosive = (weapon.getType() == com.zombiesurvival.weapons.WeaponType.GRENADE_LAUNCHER);
                registry.addBullet(new Bullet(spawnX, spawnY, vx, vy, weapon.getType().getDamage(), explosive, false, 1.8));
            }

            // DSA REQUIREMENT: BFS Gunshot Sound Wave Propagation
            // Gun noise travels through connected hallways and rooms up to sound radius, awakening zombies
            int soundRadiusHops = weapon.getType().getSoundRadiusTiles();
            BFSPathfinder.propagateSoundAlert(gameMap, player.getPosition(), soundRadiusHops, registry.getZombieList());
        }
    }

    private void render() {
        double screenW = canvas.getWidth();
        double screenH = canvas.getHeight();

        // Clear canvas
        gc.setFill(Color.web("#090b0e"));
        gc.fillRect(0, 0, screenW, screenH);

        // 1. World Rendering Pass
        gc.save();
        gc.translate(-camera.getRenderOriginX(), -camera.getRenderOriginY());

        double minX = camera.getRenderOriginX();
        double minY = camera.getRenderOriginY();
        double maxX = minX + camera.getViewportWidth();
        double maxY = minY + camera.getViewportHeight();

        // Render Map Tiles
        gameMap.render(gc, minX, minY, maxX, maxY);

        // Render Blood Decals on Floor
        for (BloodDecal decal : registry.getBloodDecals()) {
            decal.render(gc);
        }

        // Render Loot Crates
        for (LootCrate crate : registry.getLootCrates()) {
            crate.render(gc);
        }

        // Render Explosive Barrels
        for (ExplosiveBarrel barrel : registry.getBarrels()) {
            if (barrel.isAlive()) {
                barrel.render(gc);
            }
        }

        // Render Zombies
        for (Zombie zombie : registry.getZombies()) {
            if (zombie.isAlive()) {
                zombie.render(gc);
            }
        }

        // Render Player
        player.render(gc);

        // Render Bullets
        for (Bullet bullet : registry.getBullets()) {
            bullet.render(gc);
        }

        // Render Particle Effects
        particleSystem.render(gc);

        // Cinematic Vignette / Flashlight Shadow Darkness Pass
        renderAtmosphericLighting(gc, minX, minY, maxX, maxY);

        // World-space DSA Overlay if enabled
        dsaOverlay.render(gc, screenW, screenH, camera, gameMap, player, registry, waveQueue, threatPriorityQueue, collisionSystem);

        gc.restore();

        // 2. Screen-Space UI Rendering Pass
        hud.render(gc, screenW, screenH, player, waveQueue, threatPriorityQueue, registry.getActiveZombieCount());
        minimap.render(gc, screenW, gameMap, player, registry.getZombies(), registry.getLootCrates());
        scoreboardOverlay.render(gc, screenW, screenH, state == GameState.GAME_OVER, state == GameState.PAUSED, player, waveQueue.getCurrentWave(), survivalTime, scoreManager);
    }

    private void renderAtmosphericLighting(GraphicsContext gc, double minX, double minY, double maxX, double maxY) {
        // Deep ambient darkness overlay with soft player peripheral vision lighting
        double px = player.getX();
        double py = player.getY();
        double lightRadius = 380.0;

        RadialGradient ambientVision = new RadialGradient(
                0, 0, px, py, lightRadius, false, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.color(0.02, 0.04, 0.07, 0.0)),
                new Stop(0.55, Color.color(0.02, 0.04, 0.07, 0.35)),
                new Stop(1.0, Color.color(0.01, 0.02, 0.05, 0.78))
        );

        gc.setFill(ambientVision);
        gc.fillRect(minX, minY, camera.getViewportWidth(), camera.getViewportHeight());
    }

    public void handleResize(double width, double height) {
        canvas.setWidth(width);
        canvas.setHeight(height);
        if (camera != null) {
            camera.resize(width, height);
        }
    }
}

