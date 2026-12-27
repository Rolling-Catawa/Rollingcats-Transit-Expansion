package cn.jstxjf_.rte.physics;

public final class TrackGeometry {

    public static final double STRAIGHT = Double.POSITIVE_INFINITY;
    private static final double EPSILON = 1e-9;

    private TrackGeometry() {
    }

    public static double grade(double x1, double y1, double z1, double x2, double y2, double z2) {
        final double run = Math.hypot(x2 - x1, z2 - z1);
        return run < EPSILON ? 0 : (y2 - y1) / run;
    }

    public static double radius(double x1, double z1, double x2, double z2, double x3, double z3) {
        final double a = Math.hypot(x2 - x1, z2 - z1);
        final double b = Math.hypot(x3 - x2, z3 - z2);
        final double c = Math.hypot(x3 - x1, z3 - z1);
        final double twiceArea = Math.abs((x2 - x1) * (z3 - z1) - (z2 - z1) * (x3 - x1));
        if (twiceArea < EPSILON * Math.max(1, a * b)) {
            return STRAIGHT;
        }
        return a * b * c / (2 * twiceArea);
    }
}
