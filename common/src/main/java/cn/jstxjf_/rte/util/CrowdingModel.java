package cn.jstxjf_.rte.util;

public final class CrowdingModel {

    public static final double MAX_LOAD = 1.2;
    private static final double PASSENGERS_PER_BLOCK = 6;
    private static final double MIN_CAPACITY = 20;
    private static final double[] LEVEL_THRESHOLDS = {0.4, 0.7, 0.95};

    private CrowdingModel() {
    }

    public static double load(long vehicleId, int stopIndex, int car, int cars, long dayTime, int players, double carLength) {
        final double base = timeOfDay(dayTime) * carPosition(car, cars);
        final double stopVariation = signedNoise(vehicleId, stopIndex, -1) * 0.18;
        final double carVariation = signedNoise(vehicleId, stopIndex, car) * 0.08;
        final double capacity = Math.max(MIN_CAPACITY, carLength * PASSENGERS_PER_BLOCK);
        final double simulated = clamp(base * (1 + stopVariation) + carVariation);
        return clamp(simulated + Math.max(0, players) / capacity);
    }

    public static int level(double load) {
        int level = 0;
        while (level < LEVEL_THRESHOLDS.length && load >= LEVEL_THRESHOLDS[level]) {
            level++;
        }
        return level;
    }

    private static double timeOfDay(long dayTime) {
        final double hour = ((Math.floorMod(dayTime, 24000L) / 1000.0) + 6) % 24;
        final double daytime = smoothStep(5, 7, hour) * (1 - smoothStep(21, 24, hour));
        final double morningPeak = Math.exp(-square((hour - 8) / 1.2));
        final double eveningPeak = Math.exp(-square((hour - 18) / 1.4));
        return 0.08 + 0.32 * daytime + 0.55 * morningPeak + 0.5 * eveningPeak;
    }

    private static double carPosition(int car, int cars) {
        if (cars <= 1) {
            return 1;
        }
        final double offset = Math.abs(2.0 * Math.max(0, Math.min(car, cars - 1)) / (cars - 1) - 1);
        return 1.1 - 0.3 * offset;
    }

    private static double signedNoise(long vehicleId, int stopIndex, int car) {
        long value = vehicleId * 0x9E3779B97F4A7C15L + stopIndex * 0xBF58476D1CE4E5B9L + (car + 7L) * 0x94D049BB133111EBL;
        value ^= value >>> 30;
        value *= 0xBF58476D1CE4E5B9L;
        value ^= value >>> 27;
        value *= 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return ((value >>> 11) * 0x1.0p-53) * 2 - 1;
    }

    private static double smoothStep(double from, double to, double value) {
        final double t = Math.max(0, Math.min(1, (value - from) / (to - from)));
        return t * t * (3 - 2 * t);
    }

    private static double square(double value) {
        return value * value;
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(MAX_LOAD, value));
    }
}
