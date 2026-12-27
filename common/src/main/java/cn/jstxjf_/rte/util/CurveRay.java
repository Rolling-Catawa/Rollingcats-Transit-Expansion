package cn.jstxjf_.rte.util;

import java.util.function.DoubleFunction;

public final class CurveRay {

    private static final double COARSE_STEP = 64;
    private static final double FINE_STEP = 0.5;
    private static final double REACH_MARGIN = 1.5;
    private static final double MIN_ALONG = 0.5;

    private CurveRay() {
    }

    public record Hit(double score, double along) {
    }

    public static Hit nearest(DoubleFunction<double[]> curve, double length, double[] eye, double[] look, double maxAlong, double maxPerpendicular) {
        if (!Double.isFinite(length) || length <= 0) {
            return null;
        }
        final int sections = (int) Math.max(1, Math.ceil(length / COARSE_STEP));
        Hit best = null;
        for (int i = 0; i < sections; i++) {
            best = search(curve, length * i / sections, length * (i + 1) / sections, eye, look, maxAlong, maxPerpendicular, best);
        }
        return best;
    }

    private static Hit search(DoubleFunction<double[]> curve, double from, double to, double[] eye, double[] look, double maxAlong, double maxPerpendicular, Hit best) {
        final double[] point = curve.apply((from + to) / 2);
        final double dx = point[0] - eye[0];
        final double dy = point[1] - eye[1];
        final double dz = point[2] - eye[2];
        final double along = dx * look[0] + dy * look[1] + dz * look[2];
        final double clamped = Math.max(MIN_ALONG, Math.min(maxAlong, along));
        final double px = dx - look[0] * clamped;
        final double py = dy - look[1] * clamped;
        final double pz = dz - look[2] * clamped;
        final double distance = Math.sqrt(px * px + py * py + pz * pz);
        if (distance > maxPerpendicular + (to - from) / 2 * REACH_MARGIN) {
            return best;
        }
        if (to - from > FINE_STEP) {
            final double middle = (from + to) / 2;
            final Hit first = search(curve, from, middle, eye, look, maxAlong, maxPerpendicular, best);
            return search(curve, middle, to, eye, look, maxAlong, maxPerpendicular, first);
        }
        if (along != clamped || distance > maxPerpendicular) {
            return best;
        }
        final double score = distance * distance * 64 + along;
        return best == null || score < best.score ? new Hit(score, along) : best;
    }
}
