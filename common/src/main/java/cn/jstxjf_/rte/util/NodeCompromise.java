package cn.jstxjf_.rte.util;

import java.util.function.DoubleUnaryOperator;

public final class NodeCompromise {

    private static final double GOLDEN = (Math.sqrt(5) - 1) / 2;
    private static final int REFINEMENTS = 40;
    private static final int GRADE_STEPS = 40;

    private NodeCompromise() {
    }

    public static double minimize(DoubleUnaryOperator cost, double low, double high, int steps) {
        final double centre = (low + high) / 2;
        final double step = (high - low) / steps;
        double best = Double.NaN;
        double bestCost = Double.POSITIVE_INFINITY;
        for (int i = 0; i <= steps; i++) {
            final double value = low + step * i;
            final double candidate = cost.applyAsDouble(value);
            if (candidate < bestCost || candidate == bestCost && Math.abs(value - centre) < Math.abs(best - centre)) {
                best = value;
                bestCost = candidate;
            }
        }
        if (Double.isNaN(best)) {
            return Double.NaN;
        }
        double from = Math.max(low, best - step);
        double to = Math.min(high, best + step);
        for (int i = 0; i < REFINEMENTS; i++) {
            final double left = to - (to - from) * GOLDEN;
            final double right = from + (to - from) * GOLDEN;
            final double leftCost = finiteOrInfinite(cost.applyAsDouble(left));
            final double rightCost = finiteOrInfinite(cost.applyAsDouble(right));
            if (leftCost < bestCost) {
                best = left;
                bestCost = leftCost;
            }
            if (rightCost < bestCost) {
                best = right;
                bestCost = rightCost;
            }
            if (leftCost < rightCost || leftCost == rightCost && best < (from + to) / 2) {
                to = right;
            } else {
                from = left;
            }
        }
        return best;
    }

    public static double sharpestCurvature(double[] xs, double[] zs) {
        double sharpest = 0;
        for (int i = 1; i + 1 < xs.length; i++) {
            final double ax = xs[i] - xs[i - 1];
            final double az = zs[i] - zs[i - 1];
            final double bx = xs[i + 1] - xs[i];
            final double bz = zs[i + 1] - zs[i];
            final double product = Math.hypot(ax, az) * Math.hypot(bx, bz) * Math.hypot(ax + bx, az + bz);
            if (product > 1E-9) {
                sharpest = Math.max(sharpest, 2 * Math.abs(ax * bz - az * bx) / product);
            }
        }
        return sharpest;
    }

    public static double grade(double averageBefore, double lengthBefore, double farBefore, double averageAfter, double lengthAfter, double farAfter) {
        final double low = Math.min(averageBefore, averageAfter);
        final double high = Math.max(averageBefore, averageAfter);
        if (high - low < 1E-9) {
            return averageBefore;
        }
        return minimize(grade -> Math.max(
            1 / GradeProfile.largestRadius(averageBefore, lengthBefore, farBefore, grade),
            1 / GradeProfile.largestRadius(averageAfter, lengthAfter, grade, farAfter)), low, high, GRADE_STEPS);
    }

    private static double finiteOrInfinite(double value) {
        return Double.isNaN(value) ? Double.POSITIVE_INFINITY : value;
    }
}
