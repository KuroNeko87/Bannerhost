// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Server-side test of "does this swing touch that box": an oriented box, a distance and an arc. */
public final class SwingGeometry {
    private SwingGeometry() {}

    public static boolean touches(Vec3 eye, float xRot, float yRot, WeaponProfile.Shape shape, double range, double angle, AABB box) {
        boolean spin = angle > 180;
        double depth = spin && shape != WeaponProfile.Shape.FORWARD_BOX ? range * 2 : range;
        Vec3 half = switch (shape) {
            case FORWARD_BOX -> new Vec3(range * 0.25, range * 0.25, depth / 2);
            case VERTICAL_PLANE -> new Vec3(range / 6, range, depth / 2);
            case HORIZONTAL_PLANE -> new Vec3(range, range / 6, depth / 2);
        };
        Vec3 z = Vec3.directionFromRotation(xRot, yRot);
        Vec3 y = Vec3.directionFromRotation(xRot - 90, yRot);
        Vec3 x = z.cross(y);
        Vec3 center = spin ? eye : eye.add(z.scale(half.z));
        if (!overlap(center, x, y, z, half, box)) return false;

        Vec3 nearest = new Vec3(Mth.clamp(eye.x, box.minX, box.maxX), Mth.clamp(eye.y, box.minY, box.maxY), Mth.clamp(eye.z, box.minZ, box.maxZ)).subtract(eye);
        if (nearest.length() > range) return false;
        if (angle <= 0) return true;
        double max = Math.min(angle, 360) / 2;
        return degrees(box.getCenter().subtract(eye), z) <= max || degrees(nearest, z) <= max;
    }

    private static double degrees(Vec3 a, Vec3 b) {
        double l = a.length() * b.length();
        return l < 1.0E-7 ? 0 : Math.toDegrees(Math.acos(Mth.clamp(a.dot(b) / l, -1, 1)));
    }

    /** Separating axis test between an oriented box and an axis-aligned one. */
    private static boolean overlap(Vec3 c, Vec3 x, Vec3 y, Vec3 z, Vec3 h, AABB box) {
        Vec3 d = box.getCenter().subtract(c);
        Vec3 e = new Vec3(box.getXsize() / 2, box.getYsize() / 2, box.getZsize() / 2);
        Vec3[] o = {x, y, z}, w = {new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, 0, 1)};
        for (var a : o) if (gap(a, d, o, h, e)) return false;
        for (var a : w) if (gap(a, d, o, h, e)) return false;
        for (var a : o) for (var b : w) if (gap(a.cross(b), d, o, h, e)) return false;
        return true;
    }

    private static boolean gap(Vec3 axis, Vec3 d, Vec3[] o, Vec3 h, Vec3 e) {
        if (axis.lengthSqr() < 1.0E-8) return false;
        double r = Math.abs(o[0].dot(axis)) * h.x + Math.abs(o[1].dot(axis)) * h.y + Math.abs(o[2].dot(axis)) * h.z
                + Math.abs(axis.x) * e.x + Math.abs(axis.y) * e.y + Math.abs(axis.z) * e.z;
        return Math.abs(d.dot(axis)) > r;
    }
}
