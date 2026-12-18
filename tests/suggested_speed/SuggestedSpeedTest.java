import cn.jstxjf_.rte.util.SuggestedSpeed;

public class SuggestedSpeedTest {

    public static void main(String[] args) {
        followsGeneralSectionValuesWithoutCant();
        cantOfSeventyMillimetresMatchesTheGeneralValue();
        moreInwardCantAllowsMoreSpeed();
        outwardCantLowersTheSpeed();
        rightCurveLeansInwardWithPositiveRoll();
        extremeInputStaysInRange();
        System.out.println("SuggestedSpeed PASS");
    }

    private static void followsGeneralSectionValuesWithoutCant() {
        near(200, SuggestedSpeed.withoutCant(3500), 6);
        near(160, SuggestedSpeed.withoutCant(2000), 7);
        near(120, SuggestedSpeed.withoutCant(1200), 3);
        near(100, SuggestedSpeed.withoutCant(800), 4);
    }

    private static void cantOfSeventyMillimetresMatchesTheGeneralValue() {
        final double angle = Math.asin(70D / 1500);
        near(SuggestedSpeed.withoutCant(1200), SuggestedSpeed.withCant(1200, angle), 0.2);
    }

    private static void moreInwardCantAllowsMoreSpeed() {
        double previous = 0;
        for (int degrees = 0; degrees <= 80; degrees += 2) {
            final double current = SuggestedSpeed.withCant(300, Math.toRadians(degrees));
            check(current >= previous, "speed grows with cant at " + degrees);
            previous = current;
        }
    }

    private static void outwardCantLowersTheSpeed() {
        check(SuggestedSpeed.withCant(800, Math.toRadians(-1)) < SuggestedSpeed.withCant(800, 0), "outward cant");
        near(SuggestedSpeed.MIN_KPH, SuggestedSpeed.withCant(800, Math.toRadians(-20)), 1E-9);
    }

    private static void rightCurveLeansInwardWithPositiveRoll() {
        near(0.1, SuggestedSpeed.inwardRoll(0.1, 1, 0, 1, 0.1), 1E-9);
        near(-0.1, SuggestedSpeed.inwardRoll(0.1, 1, 0, 1, -0.1), 1E-9);
    }

    private static void extremeInputStaysInRange() {
        for (final double radius : new double[]{0, 1, 5, 120, 1E6}) {
            for (int degrees = -180; degrees <= 180; degrees += 5) {
                final double speed = SuggestedSpeed.withCant(radius, Math.toRadians(degrees));
                check(speed >= SuggestedSpeed.MIN_KPH && speed <= SuggestedSpeed.MAX_KPH, "range " + radius + " " + degrees);
            }
            final double speed = SuggestedSpeed.withoutCant(radius);
            check(speed >= SuggestedSpeed.MIN_KPH && speed <= SuggestedSpeed.MAX_KPH, "range " + radius);
        }
    }

    private static void near(double expected, double actual, double tolerance) {
        check(Math.abs(expected - actual) <= tolerance, "expected " + expected + " got " + actual);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
