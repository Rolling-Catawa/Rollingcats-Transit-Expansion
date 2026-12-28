import cn.jstxjf_.rte.util.CurveHeightProfile;

public class CurveHeightProfileTest {

    private static final double STEEPEST = 2;

    public static void main(String[] args) {
        keepsBothEndsAndTheirGrades();
        keepsTheRequestedRadiusOnACurve();
        negativeRadiusGivesOneGrade();
        tooLargeRadiusUsesTheLargest();
        reversedCurveHasTheSameHeights();
        zeroRadiusChangesNothing();
        loopIsLeftAlone();
        System.out.println("CurveHeightProfile PASS");
    }

    private static Cubic curve(double pitchStart, double pitchEnd) {
        final double handle = 40;
        return new Cubic(
            0, 60, 0,
            handle * Math.cos(pitchStart), 60 + handle * Math.sin(pitchStart), 0,
            100, 64 - handle * Math.sin(pitchEnd), 60 - handle * Math.cos(pitchEnd),
            100, 64, 60);
    }

    private static CurveHeightProfile profile(Cubic curve) {
        return CurveHeightProfile.sample(curve.getLength(), curve::getPosition, STEEPEST);
    }

    private static void keepsBothEndsAndTheirGrades() {
        final Cubic curve = curve(0, Math.atan(0.02));
        final CurveHeightProfile profile = profile(curve).withRadius(500);
        near(60, profile.height(0), 1E-9, "start height");
        near(64, profile.height(curve.getLength()), 1E-9, "end height");
        near(0, grade(curve, profile, 0, 0.5), 2E-3, "level start");
        near(0.02, grade(curve, profile, curve.getLength() - 0.5, 0.5), 2E-3, "20 permille end");
    }

    private static void keepsTheRequestedRadiusOnACurve() {
        final Cubic curve = curve(0, 0);
        final double radius = 300;
        final CurveHeightProfile profile = profile(curve).withRadius(radius);
        final double length = curve.getLength();
        double sharpest = 0;
        for (double s = 2; s < length - 2; s += 0.5) {
            final double before = grade(curve, profile, s - 1, 1);
            final double after = grade(curve, profile, s, 1);
            sharpest = Math.max(sharpest, Math.abs(after - before) / horizontal(curve, s - 0.5, 1));
        }
        near(1 / radius, sharpest, 2E-4, "vertical curvature");
    }

    private static void negativeRadiusGivesOneGrade() {
        final Cubic curve = curve(0, 0);
        final CurveHeightProfile profile = profile(curve).withRadius(-1);
        final double average = 4 / profile(curve).horizontalLength();
        for (double s = 0; s < curve.getLength() - 1; s += 5) {
            near(average, grade(curve, profile, s, 1), 1E-3, "constant grade");
        }
    }

    private static void tooLargeRadiusUsesTheLargest() {
        final Cubic curve = curve(0, 0);
        final CurveHeightProfile sampled = profile(curve);
        final double largest = sampled.largestRadius();
        same(largest > 100 && largest < 1E6, "largest radius is " + largest);
        near(sampled.withRadius(largest).height(30), sampled.withRadius(largest * 5).height(30), 1E-6, "clamped radius");
    }

    private static void reversedCurveHasTheSameHeights() {
        final Cubic curve = curve(Math.atan(0.03), Math.atan(-0.01));
        final Cubic reversed = curve.reversed();
        final CurveHeightProfile forward = profile(curve).withRadius(400);
        final CurveHeightProfile backward = profile(reversed).withRadius(400);
        for (double s = 0; s <= curve.getLength(); s += 3) {
            near(forward.height(s), backward.height(reversed.getLength() - s), 1E-2, "reversed height at " + s);
        }
    }

    private static void zeroRadiusChangesNothing() {
        same(!profile(curve(0, 0)).withRadius(0).applies(), "zero keeps the curve");
        same(profile(curve(0, 0)).withRadius(200).applies(), "positive radius applies");
    }

    private static void loopIsLeftAlone() {
        final Cubic loop = new Cubic(0, 60, 0, 60, 60, 0, 60, 90, 0, 0, 90, 0);
        same(!profile(loop).withRadius(200).applies(), "a loop has no grade profile");
        same(!CurveHeightProfile.sample(0, distance -> new double[3], STEEPEST).withRadius(200).applies(), "empty curve");
    }

    private static double horizontal(Cubic curve, double s, double step) {
        final double[] first = curve.getPosition(s);
        final double[] second = curve.getPosition(s + step);
        return Math.hypot(second[0] - first[0], second[2] - first[2]);
    }

    private static double grade(Cubic curve, CurveHeightProfile profile, double s, double step) {
        return (profile.height(s + step) - profile.height(s)) / horizontal(curve, s, step);
    }

    private static void near(double expected, double actual, double tolerance, String name) {
        if (!(Math.abs(expected - actual) <= tolerance)) {
            throw new AssertionError(name + ": expected " + expected + ", got " + actual);
        }
    }

    private static void same(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError(name);
        }
    }

    private static final class Cubic {

        private static final int STEPS = 20000;

        private final double[] controls;
        private final double[] distances = new double[STEPS + 1];

        private Cubic(double... controls) {
            this.controls = controls;
            double[] previous = at(0);
            for (int i = 1; i <= STEPS; i++) {
                final double[] current = at((double) i / STEPS);
                distances[i] = distances[i - 1] + Math.sqrt(Math.pow(current[0] - previous[0], 2) + Math.pow(current[1] - previous[1], 2) + Math.pow(current[2] - previous[2], 2));
                previous = current;
            }
        }

        private double getLength() {
            return distances[STEPS];
        }

        private Cubic reversed() {
            final double[] swapped = new double[12];
            for (int i = 0; i < 4; i++) {
                System.arraycopy(controls, i * 3, swapped, (3 - i) * 3, 3);
            }
            return new Cubic(swapped);
        }

        private double[] getPosition(double distance) {
            if (distance <= 0) {
                return at(0);
            }
            if (distance >= getLength()) {
                return at(1);
            }
            final int found = java.util.Arrays.binarySearch(distances, distance);
            final int index = found >= 0 ? Math.min(found, STEPS - 1) : -found - 2;
            final double part = (distance - distances[index]) / (distances[index + 1] - distances[index]);
            return at((index + part) / STEPS);
        }

        private double[] at(double t) {
            final double s = 1 - t;
            final double[] point = new double[3];
            for (int axis = 0; axis < 3; axis++) {
                point[axis] = s * s * s * controls[axis] + 3 * s * s * t * controls[3 + axis] + 3 * s * t * t * controls[6 + axis] + t * t * t * controls[9 + axis];
            }
            return point;
        }
    }
}
