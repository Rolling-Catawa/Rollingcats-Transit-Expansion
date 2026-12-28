package cn.jstxjf_.rte.util;

public final class GradeProfile {

    private static final int ITERATIONS = 80;

    private final double startY;
    private final double endY;
    private final double length;
    private final double startGrade;
    private final double middleGrade;
    private final double endGrade;
    private final double startCurve;
    private final double endCurve;

    private GradeProfile(double startY, double endY, double length, double startGrade, double middleGrade, double endGrade, double radius) {
        this.startY = startY;
        this.endY = endY;
        this.length = length;
        this.startGrade = startGrade;
        this.middleGrade = middleGrade;
        this.endGrade = endGrade;
        this.startCurve = Math.abs(middleGrade - startGrade) * radius;
        this.endCurve = Math.abs(endGrade - middleGrade) * radius;
    }

    public static GradeProfile solve(double startY, double endY, double length, double startGrade, double endGrade, double radius) {
        final double average = length > 0 ? (endY - startY) / length : 0;
        final double first = Double.isFinite(startGrade) ? startGrade : Double.NaN;
        final double last = Double.isFinite(endGrade) ? endGrade : Double.NaN;
        if (!(length > 0) || radius < 0 || isOpenOrEqual(first, average) && isOpenOrEqual(last, average)) {
            return new GradeProfile(startY, endY, length, average, average, average, 0);
        }
        final double largest = largestRadius(average, length, first, last);
        final double used = radius > 0 && radius < largest ? radius : largest;
        final double middle = middleGrade(average, length, first, last, used);
        return new GradeProfile(startY, endY, length,
            Double.isNaN(first) ? middle : first, middle, Double.isNaN(last) ? middle : last, used);
    }

    public static double largestRadius(double average, double length, double startGrade, double endGrade) {
        double low = 0;
        double high = 1;
        while (high < 1E9 && fits(average, length, startGrade, endGrade, high)) {
            low = high;
            high *= 2;
        }
        for (int i = 0; i < ITERATIONS; i++) {
            final double candidate = (low + high) / 2;
            if (fits(average, length, startGrade, endGrade, candidate)) {
                low = candidate;
            } else {
                high = candidate;
            }
        }
        return low;
    }

    public double height(double distance) {
        final double position = Math.max(0, Math.min(length, distance));
        if (position < startCurve) {
            return startY + startGrade * position + (middleGrade - startGrade) * position * position / (2 * startCurve);
        }
        final double remaining = length - position;
        if (remaining < endCurve) {
            return endY - endGrade * remaining - (middleGrade - endGrade) * remaining * remaining / (2 * endCurve);
        }
        return startY + (startGrade + middleGrade) / 2 * startCurve + middleGrade * (position - startCurve);
    }

    public double gradeAt(double distance) {
        final double position = Math.max(0, Math.min(length, distance));
        if (position < startCurve) {
            return startGrade + (middleGrade - startGrade) * position / startCurve;
        }
        final double remaining = length - position;
        return remaining < endCurve ? endGrade + (middleGrade - endGrade) * remaining / endCurve : middleGrade;
    }

    public double length() {
        return length;
    }

    public double steepestGrade() {
        return Math.max(Math.abs(middleGrade), Math.max(Math.abs(startGrade), Math.abs(endGrade)));
    }

    private static boolean isOpenOrEqual(double grade, double average) {
        return Double.isNaN(grade) || Math.abs(grade - average) < 1E-9;
    }

    private static boolean fits(double average, double length, double first, double last, double radius) {
        final double middle = middleGrade(average, length, first, last, radius);
        return !Double.isNaN(middle) && deviation(middle, first) * radius + deviation(middle, last) * radius <= length + 1E-9;
    }

    private static double deviation(double middle, double grade) {
        return Double.isNaN(grade) ? 0 : Math.abs(grade - middle);
    }

    private static double middleGrade(double average, double length, double first, double last, double radius) {
        final double reach = 1 + Math.abs(average) + (Double.isNaN(first) ? 0 : Math.abs(first)) + (Double.isNaN(last) ? 0 : Math.abs(last));
        double best = Double.NaN;
        double bestDistance = Double.MAX_VALUE;
        final double[] edges = edges(average, first, last, reach);
        for (int i = 0; i + 1 < edges.length; i++) {
            double low = edges[i];
            double high = edges[i + 1];
            final double[] turning = turningPoints(low, high, length, first, last, radius);
            double from = low;
            for (final double to : turning) {
                final double root = root(from, to, average, length, first, last, radius);
                if (!Double.isNaN(root) && Math.abs(root - average) < bestDistance) {
                    best = root;
                    bestDistance = Math.abs(root - average);
                }
                from = to;
            }
        }
        return best;
    }

    private static double[] edges(double average, double first, double last, double reach) {
        return java.util.stream.DoubleStream.of(average - reach, average, first, last, average + reach)
            .filter(value -> !Double.isNaN(value)).sorted().distinct().toArray();
    }

    private static double[] turningPoints(double low, double high, double length, double first, double last, double radius) {
        final double centre = (low + high) / 2;
        final double signFirst = Double.isNaN(first) ? 0 : Math.signum(centre - first);
        final double signLast = Double.isNaN(last) ? 0 : Math.signum(centre - last);
        final double slope = signFirst + signLast;
        if (slope == 0) {
            return new double[]{high};
        }
        final double offset = (Double.isNaN(first) ? 0 : signFirst * first) + (Double.isNaN(last) ? 0 : signLast * last);
        final double turning = (length / radius + offset) / slope;
        return turning > low && turning < high ? new double[]{turning, high} : new double[]{high};
    }

    private static double root(double low, double high, double average, double length, double first, double last, double radius) {
        double from = low;
        double to = high;
        final double atLow = error(from, average, length, first, last, radius);
        final double atHigh = error(to, average, length, first, last, radius);
        if (atLow == 0) {
            return from;
        }
        if (atHigh == 0) {
            return to;
        }
        if (atLow > 0 == atHigh > 0) {
            return Double.NaN;
        }
        for (int i = 0; i < ITERATIONS; i++) {
            final double middle = (from + to) / 2;
            if (error(middle, average, length, first, last, radius) > 0 == atLow > 0) {
                from = middle;
            } else {
                to = middle;
            }
        }
        return (from + to) / 2;
    }

    private static double error(double middle, double average, double length, double first, double last, double radius) {
        final double start = Double.isNaN(first) ? 0 : Math.abs(middle - first) * (first - middle);
        final double end = Double.isNaN(last) ? 0 : Math.abs(middle - last) * (last - middle);
        return middle * length + radius * (start + end) / 2 - average * length;
    }
}
