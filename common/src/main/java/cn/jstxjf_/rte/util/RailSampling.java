package cn.jstxjf_.rte.util;

public final class RailSampling {

    private static final int MAX_STEPS = 20_000;

    private RailSampling() {
    }

    public static double boundedInterval(double interval, double length) {
        return length / MAX_STEPS > interval ? length / MAX_STEPS : interval;
    }
}
