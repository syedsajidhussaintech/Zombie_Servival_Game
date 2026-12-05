package com.zombiesurvival.entities;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.Random;

public class BloodDecal {
    private final double x;
    private final double y;
    private final double angle;
    private final double scale;
    private final Color color;
    private final double[] blobX;
    private final double[] blobY;
    private final double[] blobR;

    public BloodDecal(double x, double y, double baseAngle, boolean isToxic) {
        this.x = x;
        this.y = y;
        this.angle = baseAngle + (Math.random() - 0.5) * 0.8;
        this.scale = 0.8 + Math.random() * 0.9;

        Random rand = new Random();
        if (isToxic) {
            this.color = Color.color(0.18 + rand.nextDouble() * 0.1, 0.75 + rand.nextDouble() * 0.2, 0.15, 0.65);
        } else {
            // Dark dried arterial crimson
            this.color = Color.color(0.42 + rand.nextDouble() * 0.15, 0.02, 0.04, 0.7);
        }

        int count = 4 + rand.nextInt(5);
        this.blobX = new double[count];
        this.blobY = new double[count];
        this.blobR = new double[count];

        for (int i = 0; i < count; i++) {
            double dist = rand.nextDouble() * 16.0 * scale;
            double a = angle + (rand.nextDouble() - 0.5) * 1.5;
            blobX[i] = Math.cos(a) * dist;
            blobY[i] = Math.sin(a) * dist;
            blobR[i] = (3.0 + rand.nextDouble() * 8.0) * scale;
        }
    }

    public void render(GraphicsContext gc) {
        gc.save();
        gc.translate(x, y);
        gc.setFill(color);

        for (int i = 0; i < blobX.length; i++) {
            gc.fillOval(blobX[i] - blobR[i], blobY[i] - blobR[i], blobR[i] * 2, blobR[i] * 2);
        }

        gc.restore();
    }
}

