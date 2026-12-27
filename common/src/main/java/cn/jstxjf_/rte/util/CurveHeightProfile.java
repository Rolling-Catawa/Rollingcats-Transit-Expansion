package cn.jstxjf_.rte.util;

import java.util.function.DoubleFunction;

public final class CurveHeightProfile {

    private static final double SAMPLE_SPACING = 0.25;
    private static final int MIN_SAMPLES = 64;
    private static final int MAX_SAMPLES = 2048;
    private static final double LARGEST_GRADE_STEP = 0.05;

    private final double length;
    private final double[] horizontal;
    private final double startY;
    private final double endY;
    private final double startGrade;
    private final double endGrade;
    private final GradeProfile profile;

    private CurveHeightProfile(double length, double[] horizontal, double startY, double endY, double startGrade, double endGrade, GradeProfile profile) {
        this.length = length;
        this.horizontal = horizontal;
        this.startY = startY;
        this.endY = endY;
        this.startGrade = startGrade;
        this.endGrade = endGrade;
        this.profile = profile;
    }

    public static CurveHeightProfile sample(double length, DoubleFunction<double[]> curve, double steepestGrade) {
        if (!(length > 0) || !Double.isFinite(length)) {
            return new CurveHeightProfile(0, null, 0, 0, 0, 0, null);
        }
        final int samples = (int) Math.max(MIN_SAMPLES, Math.min(MAX_SAMPLES, Math.ceil(length / SAMPLE_SPACING)));
        final double[] horizontal = new double[samples + 1];
        final double[] first = curve.apply(0);
        double[] previous = first;
        boolean gentle = true;
        for (int i = 1; i <= samples; i++) {
            final double[] current = curve.apply(length * i / samples);
            final double step = Math.hypot(current[0] - previous[0], current[2] - previous[2]);
            gentle &= step > 0 && Math.abs(current[1] - previous[1]) <= steepestGrade * step;
            horizontal[i] = horizontal[i - 1] + step;
            previous = current;
        }
        final double gradeStep = Math.min(LARGEST_GRADE_STEP, length / 64);
        return new CurveHeightProfile(length, gentle ? horizontal : null, first[1], previous[1],
            grade(first, curve.apply(gradeStep)), grade(curve.apply(length - gradeStep), previous), null);
    }

    public CurveHeightProfile withRadius(double radius) {
        final GradeProfile solved = horizontal == null || radius == 0 ? null
            : GradeProfile.solve(startY, endY, horizontalLength(), startGrade, endGrade, radius);
        return new CurveHeightProfile(length, horizontal, startY, endY, startGrade, endGrade, solved);
    }

    public boolean isGentle() {
        return horizontal != null;
    }

    public boolean applies() {
        return profile != null;
    }

    public double height(double distance) {
        final double position = Math.max(0, Math.min(length, distance)) / length * (horizontal.length - 1);
        final int index = Math.min(horizontal.length - 2, (int) position);
        return profile.height(horizontal[index] + (horizontal[index + 1] - horizontal[index]) * (position - index));
    }

    public double horizontalLength() {
        return horizontal == null ? 0 : horizontal[horizontal.length - 1];
    }

    public double largestRadius() {
        return horizontal == null ? 0
            : GradeProfile.largestRadius((endY - startY) / horizontalLength(), horizontalLength(), startGrade, endGrade);
    }

    public double steepestGrade() {
        return profile == null ? Double.NaN : profile.steepestGrade();
    }

    private static double grade(double[] from, double[] to) {
        final double step = Math.hypot(to[0] - from[0], to[2] - from[2]);
        return step < 1E-9 ? 0 : (to[1] - from[1]) / step;
    }
}
