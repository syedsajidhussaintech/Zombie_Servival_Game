package com.zombiesurvival.engine;

import com.zombiesurvival.entities.ZombieType;
import com.zombiesurvival.weapons.WeaponType;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Procedural Audio Synthesizer:
 * Generates low-latency sound effects purely via javax.sound.sampled standard library.
 * Zero external asset files needed — 100% reliable across all systems.
 */
public class SoundSystem {
    private static final float SAMPLE_RATE = 22050f;
    private final ExecutorService soundPool;
    private final Random random = new Random();
    private boolean enabled = true;

    public SoundSystem() {
        this.soundPool = Executors.newFixedThreadPool(4, r -> {
            Thread t = new Thread(r, "AudioSynthesizer");
            t.setDaemon(true);
            return t;
        });
    }

    public void playGunshot(WeaponType type) {
        if (!enabled) return;
        soundPool.submit(() -> {
            switch (type) {
                case PISTOL -> playSynthesized(createCrackSound(0.08, 1200, 80));
                case SHOTGUN -> playSynthesized(createBoomSound(0.24, 220, 40, true));
                case ASSAULT_RIFLE -> playSynthesized(createCrackSound(0.06, 950, 110));
                case GRENADE_LAUNCHER -> playSynthesized(createBoomSound(0.35, 140, 30, true));
            }
        });
    }

    public void playReload() {
        if (!enabled) return;
        soundPool.submit(() -> playSynthesized(createClickSound()));
    }

    public void playZombieHit() {
        if (!enabled) return;
        soundPool.submit(() -> playSynthesized(createFleshHitSound()));
    }

    public void playZombieDeath(ZombieType type) {
        if (!enabled) return;
        soundPool.submit(() -> {
            double freq = (type == ZombieType.BRUTE || type == ZombieType.BOSS) ? 65.0 : 130.0;
            double dur = (type == ZombieType.BOSS) ? 0.65 : 0.28;
            playSynthesized(createGroanSound(dur, freq));
        });
    }

    public void playPlayerHurt() {
        if (!enabled) return;
        soundPool.submit(() -> playSynthesized(createPlayerPainSound()));
    }

    public void playExplosion() {
        if (!enabled) return;
        soundPool.submit(() -> playSynthesized(createBoomSound(0.55, 90, 20, true)));
    }

    public void playLootPickup() {
        if (!enabled) return;
        soundPool.submit(() -> playSynthesized(createChimeSound()));
    }

    private void playSynthesized(byte[] buffer) {
        try {
            AudioFormat format = new AudioFormat(SAMPLE_RATE, 8, 1, false, false);
            AudioInputStream ais = new AudioInputStream(new ByteArrayInputStream(buffer), format, buffer.length);
            Clip clip = AudioSystem.getClip();
            clip.open(ais);
            clip.start();
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
        } catch (Exception ignored) {
            // Audio output device unavailable or busy
        }
    }

    private byte[] createCrackSound(double duration, double startFreq, double endFreq) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] data = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double freq = startFreq + (endFreq - startFreq) * t;
            double wave = Math.sin(2.0 * Math.PI * freq * (i / SAMPLE_RATE));
            double noise = (random.nextDouble() * 2.0 - 1.0) * 0.45;
            double env = Math.exp(-t * 12.0); // Sharp decay
            int val = (int) ((wave * 0.55 + noise) * env * 120.0 + 128.0);
            data[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return data;
    }

    private byte[] createBoomSound(double duration, double startFreq, double endFreq, boolean heavyNoise) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] data = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double freq = startFreq * (1.0 - t) + endFreq * t;
            double wave = Math.sin(2.0 * Math.PI * freq * (i / SAMPLE_RATE));
            double noise = (random.nextDouble() * 2.0 - 1.0) * (heavyNoise ? 0.65 : 0.2);
            double env = Math.exp(-t * 5.0);
            int val = (int) ((wave * 0.4 + noise) * env * 125.0 + 128.0);
            data[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return data;
    }

    private byte[] createClickSound() {
        int samples = (int) (0.05 * SAMPLE_RATE);
        byte[] data = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double wave = Math.sin(2.0 * Math.PI * 1800.0 * (i / SAMPLE_RATE));
            double env = Math.exp(-t * 25.0);
            data[i] = (byte) ((wave * env * 100.0) + 128.0);
        }
        return data;
    }

    private byte[] createFleshHitSound() {
        int samples = (int) (0.09 * SAMPLE_RATE);
        byte[] data = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double noise = (random.nextDouble() * 2.0 - 1.0);
            double lowThud = Math.sin(2.0 * Math.PI * 110.0 * (i / SAMPLE_RATE));
            double env = Math.exp(-t * 14.0);
            data[i] = (byte) (((lowThud * 0.4 + noise * 0.6) * env * 110.0) + 128.0);
        }
        return data;
    }

    private byte[] createGroanSound(double duration, double baseFreq) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] data = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double freq = baseFreq + Math.sin(t * 8.0) * 15.0;
            double wave = Math.sin(2.0 * Math.PI * freq * (i / SAMPLE_RATE));
            double noise = (random.nextDouble() * 2.0 - 1.0) * 0.25;
            double env = (t < 0.2) ? (t / 0.2) : Math.exp(-(t - 0.2) * 4.0);
            data[i] = (byte) (((wave * 0.75 + noise) * env * 110.0) + 128.0);
        }
        return data;
    }

    private byte[] createPlayerPainSound() {
        int samples = (int) (0.16 * SAMPLE_RATE);
        byte[] data = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double wave = Math.sin(2.0 * Math.PI * 85.0 * (i / SAMPLE_RATE));
            double env = Math.exp(-t * 8.0);
            data[i] = (byte) ((wave * env * 120.0) + 128.0);
        }
        return data;
    }

    private byte[] createChimeSound() {
        int samples = (int) (0.18 * SAMPLE_RATE);
        byte[] data = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double freq = 520.0 + t * 440.0;
            double wave = Math.sin(2.0 * Math.PI * freq * (i / SAMPLE_RATE));
            double env = Math.exp(-t * 6.0);
            data[i] = (byte) ((wave * env * 100.0) + 128.0);
        }
        return data;
    }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isEnabled() { return enabled; }
}

