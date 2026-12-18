import cn.jstxjf_.rte.util.GradeProfile;

public class GradeProfileTest {

    private static final double OPEN = Double.NaN;

    public static void main(String[] args) {
        continuesThePreviousGradeStraight();
        followsThePreviousGradeIntoLevelTrack();
        meetsEveryRequestedGrade();
        keepsTheRequestedRadius();
        reversedRailHasTheSameShape();
        openEndHasOnlyOneCurve();
        negativeRadiusIsStraight();
        unusualInputStaysFinite();
        System.out.println("GradeProfile PASS");
    }

    private static void continuesThePreviousGradeStraight() {
        final GradeProfile profile = GradeProfile.solve(64, 60, 100, -0.04, OPEN, 0);
        for (int i = 0; i <= 100; i++) {
            near(64 - 0.04 * i, profile.height(i), 1E-9, "straight continuation");
        }
    }

    private static void followsThePreviousGradeIntoLevelTrack() {
        final GradeProfile profile = GradeProfile.solve(64, 62, 100, -0.04, 0, 0);
        near(-0.04, slope(profile, 0, 100), 1E-4, "keeps the grade of the previous rail");
        near(0, slope(profile, 100, 100), 1E-4, "ends level");
        double previous = -1;
        for (int i = 0; i < 100; i++) {
            final double current = profile.height(i + 1) - profile.height(i);
            check(current >= previous - 1E-9, "sag curve bends only upwards");
            previous = current;
        }
    }

    private static void meetsEveryRequestedGrade() {
        for (final double start : new double[]{-0.06, -0.02, 0, 0.03, 0.1}) {
            for (final double end : new double[]{-0.05, 0, 0.04, 0.08}) {
                for (final double rise : new double[]{-6, 0, 3, 12}) {
                    for (final double radius : new double[]{0, 100, 800, 1E7}) {
                        final GradeProfile profile = GradeProfile.solve(64, 64 + rise, 120, start, end, radius);
                        final String name = start + " " + end + " " + rise + " " + radius;
                        near(64, profile.height(0), 1E-9, "start " + name);
                        near(64 + rise, profile.height(120), 1E-9, "end " + name);
                        near(start, profile.gradeAt(0), 1E-9, "start grade " + name);
                        near(end, profile.gradeAt(120), 1E-9, "end grade " + name);
                        for (double at = 0; at < 120; at += 0.25) {
                            final double step = profile.height(at + 0.25) - profile.height(at);
                            near(profile.gradeAt(at + 0.125) * 0.25, step, 2E-4, "continuous " + name + " at " + at);
                        }
                    }
                }
            }
        }
    }

    private static void keepsTheRequestedRadius() {
        final GradeProfile profile = GradeProfile.solve(64, 68, 120, 0, 0, 500);
        near(1 / 500D, (profile.gradeAt(2) - profile.gradeAt(1)), 1E-9, "curvature");
        check(profile.gradeAt(60) == profile.gradeAt(61), "straight part in the middle");
    }

    private static void reversedRailHasTheSameShape() {
        final GradeProfile forward = GradeProfile.solve(64, 69, 90, 0.02, -0.03, 300);
        final GradeProfile backward = GradeProfile.solve(69, 64, 90, 0.03, -0.02, 300);
        for (double at = 0; at <= 90; at += 1.5) {
            near(forward.height(at), backward.height(90 - at), 1E-7, "reversed at " + at);
        }
    }

    private static void openEndHasOnlyOneCurve() {
        final GradeProfile profile = GradeProfile.solve(64, 68, 120, 0, OPEN, 600);
        near(0, profile.gradeAt(0), 1E-9, "level start");
        check(profile.gradeAt(119) == profile.gradeAt(120) && profile.gradeAt(120) > 0.03, "open end keeps its grade");
    }

    private static void negativeRadiusIsStraight() {
        near(66, GradeProfile.solve(64, 68, 100, 0, 0, -1).height(50), 1E-9, "straight");
    }

    private static void unusualInputStaysFinite() {
        for (final double length : new double[]{0, 0.5, 3, 2000}) {
            for (final double grade : new double[]{-3, 0, 1, Double.NaN, Double.POSITIVE_INFINITY}) {
                for (final double radius : new double[]{Double.NaN, 0, 1E-6, 1E30, -5}) {
                    final GradeProfile profile = GradeProfile.solve(64, 80, length, grade, 0, radius);
                    for (double ratio = -0.1; ratio <= 1.1; ratio += 0.1) {
                        check(Double.isFinite(profile.height(length * ratio)), "finite " + length + " " + grade + " " + radius);
                    }
                }
            }
        }
    }

    private static double slope(GradeProfile profile, double at, double length) {
        final double from = Math.max(0, at - 1E-3);
        final double to = Math.min(length, at + 1E-3);
        return (profile.height(to) - profile.height(from)) / (to - from);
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
