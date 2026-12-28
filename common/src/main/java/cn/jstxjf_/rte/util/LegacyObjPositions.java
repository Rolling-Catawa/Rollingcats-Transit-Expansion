package cn.jstxjf_.rte.util;

public final class LegacyObjPositions {

    private LegacyObjPositions() {
    }

    public static double[] of(double x, double z, boolean mirror, boolean reversed) {
        if (mirror) {
            return reversed ? null : new double[]{-x, z};
        }
        return new double[]{x, -z * (reversed ? -1 : 1)};
    }

    public static double[] ofSingleFlip(double x, double z, boolean mirror, boolean reversed) {
        if (mirror) {
            return reversed ? null : new double[]{x, -z};
        }
        return of(x, z, false, reversed);
    }
}
