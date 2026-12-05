package com.zombiesurvival.dsa.collision;

import javafx.geometry.Point2D;

/**
 * Geometric Hitbox and Intersection tests for 2D collision detection.
 */
public class Hitbox {

    /**
     * Circle vs Circle intersection test.
     */
    public static boolean checkCircleCircle(double x1, double y1, double r1, double x2, double y2, double r2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double distSq = dx * dx + dy * dy;
        double radSum = r1 + r2;
        return distSq <= radSum * radSum;
    }

    /**
     * Circle vs Axis-Aligned Bounding Box (AABB) intersection test.
     */
    public static boolean checkCircleAABB(double cx, double cy, double cr, double minX, double minY, double maxX, double maxY) {
        double closestX = Math.max(minX, Math.min(cx, maxX));
        double closestY = Math.max(minY, Math.min(cy, maxY));
        double dx = cx - closestX;
        double dy = cy - closestY;
        return (dx * dx + dy * dy) <= (cr * cr);
    }

    /**
     * Continuous line segment vs Circle intersection (prevents high-speed bullet tunneling).
     */
    public static boolean checkSegmentCircle(Point2D p1, Point2D p2, double cx, double cy, double cr) {
        double dx = p2.getX() - p1.getX();
        double dy = p2.getY() - p1.getY();
        double lenSq = dx * dx + dy * dy;

        if (lenSq == 0) {
            return checkCircleCircle(p1.getX(), p1.getY(), 0, cx, cy, cr);
        }

        // Project circle center onto segment
        double t = Math.max(0, Math.min(1, ((cx - p1.getX()) * dx + (cy - p1.getY()) * dy) / lenSq));
        double projX = p1.getX() + t * dx;
        double projY = p1.getY() + t * dy;

        double distSq = (cx - projX) * (cx - projX) + (cy - projY) * (cy - projY);
        return distSq <= (cr * cr);
    }
}

