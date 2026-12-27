package cn.jstxjf_.rte.item;

import java.util.ArrayList;
import java.util.List;

public final class SliceStations {

    private static final double TOLERANCE = 1E-6;

    private SliceStations() {
    }

    public static double[] starts(double start, Double length, Double interval, double railLength) {
        final List<Double> result = new ArrayList<>();
        if (!reached(start, railLength)) {
            result.add(start);
            final double step = length == null || interval == null ? 0 : length + interval;
            if (step > TOLERANCE) {
                for (int i = 1; !reached(start + i * step, railLength); i++) {
                    result.add(start + i * step);
                }
            }
        }
        return result.stream().mapToDouble(Double::doubleValue).toArray();
    }

    public static double end(double start, Double length, double railLength) {
        return length == null ? railLength : Math.min(railLength, start + Math.max(0, length));
    }

    public static boolean reached(double distance, double end) {
        return distance >= end - TOLERANCE;
    }

    public static double next(double distance, double end, double increment) {
        final double next = distance + increment;
        return reached(next, end) ? end : next;
    }

    public static boolean closesRail(double end, double railLength) {
        return reached(end, railLength);
    }
}
