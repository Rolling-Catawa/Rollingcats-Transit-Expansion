import cn.jstxjf_.rte.physics.Lever;

public final class LeverTest {

    private static int failures;

    public static void main(String[] args) {
        tapMovesFivePercent();
        holdWaitsForDelayThenMovesHalfPerSecond();
        holdStopsAtDetentThenPausesThreeTenths();
        clampsAtEnds();
        emergencyNeedsSecondPressAtBrakeEnd();
        powerLeverHasNoEmergency();
        if (failures > 0) {
            System.out.println("LeverTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("LeverTest OK");
    }

    private static Lever combined() {
        return new Lever(-1, 1, new double[]{0}, -1);
    }

    private static void tapMovesFivePercent() {
        final Lever lever = combined();
        lever.set(0.2, false);
        lever.press(1);
        check("tap", 0.25, lever.value());
    }

    private static void holdWaitsForDelayThenMovesHalfPerSecond() {
        final Lever lever = combined();
        lever.set(0.2, false);
        lever.hold(1, 0.2, 0.05);
        check("hold before delay", 0.2, lever.value());
        lever.hold(1, 0.3, 0.1);
        check("hold after delay", 0.25, lever.value());
    }

    private static void holdStopsAtDetentThenPausesThreeTenths() {
        final Lever lever = combined();
        lever.set(0.1, false);
        lever.hold(-1, 1.0, 0.4);
        check("stops at detent", 0.0, lever.value());
        lever.hold(-1, 1.4, 0.2);
        check("paused at detent", 0.0, lever.value());
        lever.hold(-1, 1.6, 0.2);
        check("leaves detent", -0.05, lever.value());
    }

    private static void clampsAtEnds() {
        final Lever lever = combined();
        lever.set(0.98, false);
        lever.hold(1, 1, 1);
        check("clamp", 1.0, lever.value());
    }

    private static void emergencyNeedsSecondPressAtBrakeEnd() {
        final Lever lever = combined();
        lever.set(-0.98, false);
        lever.press(-1);
        check("reach brake end", -1.0, lever.value());
        checkTrue("not emergency yet", !lever.emergency());
        lever.press(-1);
        checkTrue("emergency", lever.emergency());
        lever.hold(-1, 2, 1);
        checkTrue("stays emergency", lever.emergency());
        lever.press(1);
        checkTrue("leaves emergency", !lever.emergency());
        check("stays at brake end", -1.0, lever.value());
    }

    private static void powerLeverHasNoEmergency() {
        final Lever lever = new Lever(0, 1, new double[0], 0);
        lever.set(0, false);
        lever.press(-1);
        lever.press(-1);
        checkTrue("no emergency", !lever.emergency());
        check("power at zero", 0.0, lever.value());
    }

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) > 1e-9) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " got " + actual);
        }
    }

    private static void checkTrue(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
