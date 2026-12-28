package cn.jstxjf_.rte.util;

import java.util.List;

public final class OrientedCollider {

    private static final double EPSILON = 1e-7;

    private OrientedCollider() {
    }

    public static double[] collide(double mx, double my, double mz,
                                   double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
                                   List<OrientedBox> boxes) {
        final double radius = Math.max(maxX - minX, maxZ - minZ) / 2;
        final double height = maxY - minY;
        final double feetX = (minX + maxX) / 2;
        final double feetZ = (minZ + maxZ) / 2;
        double[] movement = {mx, my, mz};
        for (final OrientedBox box : boxes) {
            final double[] clipped = clip(movement, feetX, minY, feetZ, radius, height, box);
            if (clipped != null) {
                movement = clipped;
            }
        }
        return movement;
    }

    private static double[] clip(double[] movement, double feetX, double feetY, double feetZ, double radius, double height, OrientedBox box) {
        final double dx = feetX - box.cx();
        final double dy = feetY - box.cy();
        final double dz = feetZ - box.cz();
        double lx = dx * box.rx() + dy * box.ry() + dz * box.rz();
        double ly = dx * box.ux() + dy * box.uy() + dz * box.uz();
        double lz = dx * box.fx() + dy * box.fy() + dz * box.fz();
        double vx0 = movement[0] * box.rx() + movement[1] * box.ry() + movement[2] * box.rz();
        final double vy0 = movement[0] * box.ux() + movement[1] * box.uy() + movement[2] * box.uz();
        double vz0 = movement[0] * box.fx() + movement[1] * box.fy() + movement[2] * box.fz();
        final double extentX = box.halfWidth() + radius;
        final double extentZ = box.halfLength() + radius;
        final double bottom = -box.halfHeight() - height;
        final double top = box.halfHeight();

        final double vy = axis(ly, vy0, bottom, top, inside(lx, -extentX, extentX) && inside(lz, -extentZ, extentZ));
        final boolean resting = vy != vy0 && vy0 < 0;
        if (resting) {
            vx0 -= movement[1] * box.ry();
            vz0 -= movement[1] * box.fy();
        }
        ly += vy;
        final double vx = axis(lx, vx0, -extentX, extentX, inside(ly, bottom, top) && inside(lz, -extentZ, extentZ));
        lx += vx;
        final double vz = axis(lz, vz0, -extentZ, extentZ, inside(ly, bottom, top) && inside(lx, -extentX, extentX));
        if (!resting && vx == vx0 && vy == vy0 && vz == vz0) {
            return null;
        }
        return new double[]{
            box.rx() * vx + box.ux() * vy + box.fx() * vz,
            box.ry() * vx + box.uy() * vy + box.fy() * vz,
            box.rz() * vx + box.uz() * vy + box.fz() * vz
        };
    }

    private static boolean inside(double value, double low, double high) {
        return value > low + EPSILON && value < high - EPSILON;
    }

    private static double axis(double position, double move, double low, double high, boolean overlapping) {
        if (!overlapping) {
            return move;
        }
        if (move > 0 && position <= low + EPSILON && position + move > low) {
            return Math.max(0, low - position);
        }
        if (move < 0 && position >= high - EPSILON && position + move < high) {
            return Math.min(0, high - position);
        }
        return move;
    }
}
