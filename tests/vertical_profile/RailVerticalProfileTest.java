import cn.jstxjf_.rte.util.RailVerticalProfile;

public class RailVerticalProfileTest {

    private static final int LOW = RailVerticalProfile.LOW_END;
    private static final int HIGH = RailVerticalProfile.HIGH_END;

    public static void main(String[] args) {
        endsMeetTheNodes();
        onlyTheChosenEndIsFlat();
        slopeNeverTurnsBack();
        arcHasTheRequestedRadius();
        openEndGradientMatchesTheCurve();
        direction();
        maximumRadiusUsesTheWholeRail();
        unusualInputStaysFinite();
        modesAreSanitized();
        System.out.println("RailVerticalProfile PASS");
    }

    private static double y(int mode, double start, double end, double length, double radius, double distance) {
        return RailVerticalProfile.height(mode, start, end, length, radius, distance);
    }

    private static void endsMeetTheNodes() {
        for (final int mode : new int[]{LOW, HIGH}) {
            for (final double radius : new double[]{-1, 0, 20, 500, 2000, 1E7}) {
                for (final double[] ends : new double[][]{{64, 68}, {68, 64}, {-10, 25}, {5, 5}}) {
                    near(ends[0], y(mode, ends[0], ends[1], 120, radius, 0), 1E-9, "start");
                    near(ends[1], y(mode, ends[0], ends[1], 120, radius, 120), 1E-9, "end");
                }
            }
        }
    }

    private static void onlyTheChosenEndIsFlat() {
        for (final double radius : new double[]{0, 500, 1E7}) {
            near(0, slope(LOW, 64, 68, radius, 0), 1E-3, "low end flat going up");
            check(slope(LOW, 64, 68, radius, 120) > 0.03, "high end stays sloped");
            near(0, slope(HIGH, 64, 68, radius, 120), 1E-3, "high end flat going up");
            check(slope(HIGH, 64, 68, radius, 0) > 0.03, "low end stays sloped");
            near(0, slope(LOW, 68, 64, radius, 120), 1E-3, "low end flat going down");
            check(slope(LOW, 68, 64, radius, 0) < -0.03, "high end stays sloped going down");
        }
    }

    private static double slope(int mode, double start, double end, double radius, double at) {
        final double step = 1E-3;
        final double from = Math.max(0, at - step);
        final double to = Math.min(120, at + step);
        return (y(mode, start, end, 120, radius, to) - y(mode, start, end, 120, radius, from)) / (to - from);
    }

    private static void slopeNeverTurnsBack() {
        for (final int mode : new int[]{LOW, HIGH}) {
            for (final double radius : new double[]{0, 50, 800, 1700}) {
                final double sign = mode == LOW ? 1 : -1;
                double previous = Double.NaN;
                for (int i = 0; i < 1200; i++) {
                    final double current = y(mode, 64, 68, 120, radius, (i + 1) / 10D) - y(mode, 64, 68, 120, radius, i / 10D);
                    check(current >= -1E-9, "rail must keep climbing");
                    check(Double.isNaN(previous) || sign * (current - previous) >= -1E-9, "only one vertical curve");
                    previous = current;
                }
            }
        }
    }

    private static void arcHasTheRequestedRadius() {
        for (final double radius : new double[]{60, 500, 1500}) {
            final double y0 = y(LOW, 64, 68, 120, radius, 0);
            final double y1 = y(LOW, 64, 68, 120, radius, 1);
            near(radius, (1 + (y1 - y0) * (y1 - y0)) / (2 * (y1 - y0)), radius * 1E-6, "radius");
        }
    }

    private static void openEndGradientMatchesTheCurve() {
        for (final double radius : new double[]{-1, 0, 60, 500, 1500, 1E7}) {
            near(slope(LOW, 64, 68, radius, 120), RailVerticalProfile.openEndGradient(4, 120, radius), 1E-4, "gradient " + radius);
        }
    }

    private static void direction() {
        for (final int mode : new int[]{LOW, HIGH}) {
            for (double distance = 0; distance <= 120; distance += 7.5) {
                near(y(mode, 64, 68, 120, 700, distance), y(mode, 68, 64, 120, 700, 120 - distance), 1E-9, "reversed rail");
            }
        }
    }

    private static void maximumRadiusUsesTheWholeRail() {
        final double maximum = RailVerticalProfile.maximumRadius(4, 120);
        near((16 + 14400) / 8D, maximum, 1E-9, "maximum");
        near(maximum - Math.sqrt(maximum * maximum - 60 * 60), y(LOW, 0, 4, 120, maximum, 60), 1E-6, "arc reaches the far end");
    }

    private static void unusualInputStaysFinite() {
        for (final int mode : new int[]{LOW, HIGH}) {
            for (final double length : new double[]{0, 0.5, 3, 4, 120}) {
                for (final double radius : new double[]{Double.NaN, Double.POSITIVE_INFINITY, 1E-6, 1, 4, 1E30}) {
                    for (double ratio = -0.1; ratio <= 1.1; ratio += 0.05) {
                        final double value = y(mode, 64, 68, length, radius, length * ratio);
                        check(value >= 64 - 1E-9 && value <= 68 + 1E-9, "value " + value + " length " + length + " radius " + radius);
                    }
                    check(Double.isFinite(RailVerticalProfile.openEndGradient(4, length, radius)), "gradient");
                }
            }
        }
    }

    private static void modesAreSanitized() {
        check(RailVerticalProfile.sanitize(-1) == RailVerticalProfile.BOTH_ENDS, "negative");
        check(RailVerticalProfile.sanitize(3) == RailVerticalProfile.BOTH_ENDS, "too large");
        check(RailVerticalProfile.sanitize(LOW) == LOW && RailVerticalProfile.sanitize(HIGH) == HIGH, "valid");
    }

    private static void near(double expected, double actual, double tolerance, String message) {
        check(Math.abs(expected - actual) <= tolerance, message + ": expected " + expected + ", got " + actual);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
