package cn.jstxjf_.rte.web.core;

import java.util.ArrayDeque;
import java.util.Arrays;

public final class PolylineSimplifier {

    public static final double[] LOD_TOLERANCES = {0.05, 0.5, 2.0, 8.0};

    private PolylineSimplifier() {
    }

    public static double[] simplify(double[] xyz, double tolerance) {
        final int count = xyz.length / 3;
        if (count < 3) {
            return xyz.clone();
        }
        final boolean[] keep = new boolean[count];
        keep[0] = true;
        keep[count - 1] = true;
        final double toleranceSquared = tolerance * tolerance;
        final ArrayDeque<int[]> ranges = new ArrayDeque<>();
        ranges.push(new int[]{0, count - 1});
        while (!ranges.isEmpty()) {
            final int[] range = ranges.pop();
            final int start = range[0];
            final int end = range[1];
            int farthest = -1;
            double farthestDistance = toleranceSquared;
            for (int i = start + 1; i < end; i++) {
                final double distance = distanceSquared(xyz, i, start, end);
                if (distance > farthestDistance) {
                    farthestDistance = distance;
                    farthest = i;
                }
            }
            if (farthest >= 0) {
                keep[farthest] = true;
                ranges.push(new int[]{start, farthest});
                ranges.push(new int[]{farthest, end});
            }
        }
        final double[] result = new double[count * 3];
        int length = 0;
        for (int i = 0; i < count; i++) {
            if (keep[i]) {
                System.arraycopy(xyz, i * 3, result, length, 3);
                length += 3;
            }
        }
        return Arrays.copyOf(result, length);
    }

    private static double distanceSquared(double[] xyz, int point, int start, int end) {
        final double px = xyz[point * 3];
        final double pz = xyz[point * 3 + 2];
        final double ax = xyz[start * 3];
        final double az = xyz[start * 3 + 2];
        final double dx = xyz[end * 3] - ax;
        final double dz = xyz[end * 3 + 2] - az;
        final double lengthSquared = dx * dx + dz * dz;
        final double t = lengthSquared == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / lengthSquared));
        final double cx = ax + t * dx - px;
        final double cz = az + t * dz - pz;
        return cx * cx + cz * cz;
    }
}
