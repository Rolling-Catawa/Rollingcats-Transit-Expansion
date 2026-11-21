package cn.jstxjf_.rte.util;

public final class MarkerInterpolation {

    private MarkerInterpolation() {
    }

    public static double[] position(double previousX, double previousZ, long previousMillis, double currentX, double currentZ, long currentMillis, long now, long maxSpanMillis) {
        final long span = currentMillis - previousMillis;
        if (span <= 0 || span > maxSpanMillis) {
            return new double[]{currentX, currentZ};
        }
        final double alpha = Math.max(0, Math.min(1, (now - currentMillis) / (double) span));
        return new double[]{previousX + (currentX - previousX) * alpha, previousZ + (currentZ - previousZ) * alpha};
    }
}
