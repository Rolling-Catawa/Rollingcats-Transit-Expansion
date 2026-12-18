package cn.jstxjf_.rte.util;

public final class RailEditRules {

    public static final double MAX_EDIT_DISTANCE = 128;

    private RailEditRules() {
    }

    public static double nearestDistanceSq(double x, double y, double z, double[] points) {
        double nearest = Double.POSITIVE_INFINITY;
        for (int i = 0; i + 2 < points.length; i += 3) {
            final int next = i + 5 < points.length ? i + 3 : i;
            nearest = Math.min(nearest, segmentDistanceSq(x, y, z, points, i, next));
        }
        return nearest;
    }

    private static double segmentDistanceSq(double x, double y, double z, double[] points, int start, int end) {
        final double dx = points[end] - points[start];
        final double dy = points[end + 1] - points[start + 1];
        final double dz = points[end + 2] - points[start + 2];
        final double lengthSq = dx * dx + dy * dy + dz * dz;
        final double projection = (x - points[start]) * dx + (y - points[start + 1]) * dy + (z - points[start + 2]) * dz;
        final double ratio = lengthSq <= 0 ? 0 : Math.max(0, Math.min(1, projection / lengthSq));
        final double offsetX = x - points[start] - dx * ratio;
        final double offsetY = y - points[start + 1] - dy * ratio;
        final double offsetZ = z - points[start + 2] - dz * ratio;
        return offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ;
    }

    public static boolean allowed(boolean op, boolean mayBuild, double distanceSq) {
        return op || (mayBuild && distanceSq <= MAX_EDIT_DISTANCE * MAX_EDIT_DISTANCE);
    }
}
