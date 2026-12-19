package cn.jstxjf_.rte.util;

public final class EndStraights {

    private static final double EMPTY = 1E-6;

    private EndStraights() {
    }

    public static double[] of(double firstLength, boolean firstStraight, double secondLength, boolean secondStraight) {
        final boolean hasFirst = firstLength > EMPTY;
        final boolean hasSecond = secondLength > EMPTY;
        final boolean firstAllowsStraight = !hasFirst || firstStraight;
        final boolean secondAllowsStraight = !hasSecond || secondStraight;
        final double first = hasFirst ? firstLength : 0;
        final double second = hasSecond ? secondLength : 0;
        return new double[]{
            firstAllowsStraight ? first + (secondAllowsStraight ? second : 0) : 0,
            secondAllowsStraight ? second + (firstAllowsStraight ? first : 0) : 0
        };
    }
}
