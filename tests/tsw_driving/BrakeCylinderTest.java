import cn.jstxjf_.rte.physics.BrakeCylinder;
import cn.jstxjf_.rte.physics.HandleState;

public final class BrakeCylinderTest {

    private static int failures;

    public static void main(String[] args) {
        simpleModeIsImmediate();
        expertApplyFollowsTwoPointFiveSeconds();
        expertReleaseFollowsFourSeconds();
        emergencyAppliesInOneSecondToFull();
        expertPowerRisesHalfPerSecondAndDropsInstantly();
        decelerationUsesServiceOrEmergency();
        if (failures > 0) {
            System.out.println("BrakeCylinderTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("BrakeCylinderTest OK");
    }

    private static void simpleModeIsImmediate() {
        final HandleState simple = new HandleState(false, 0, 0.5, false);
        check("simple pressure", 0.5, BrakeCylinder.pressure(0, simple, 0.05));
        check("simple power", 0.0, BrakeCylinder.power(0.8, simple, 0.05));
        check("simple emergency", 1.0, BrakeCylinder.pressure(0, new HandleState(false, 0, 1, true), 0.05));
    }

    private static void expertApplyFollowsTwoPointFiveSeconds() {
        check("apply", 1 - Math.exp(-1), BrakeCylinder.pressure(0, new HandleState(true, 0, 1, false), 2.5));
    }

    private static void expertReleaseFollowsFourSeconds() {
        check("release", Math.exp(-1), BrakeCylinder.pressure(1, new HandleState(true, 0, 0, false), 4.0));
    }

    private static void emergencyAppliesInOneSecondToFull() {
        check("emergency", 1 - Math.exp(-1), BrakeCylinder.pressure(0, new HandleState(true, 0, 1, true), 1.0));
    }

    private static void expertPowerRisesHalfPerSecondAndDropsInstantly() {
        check("rise", 0.25, BrakeCylinder.power(0, new HandleState(true, 1, 0, false), 0.5));
        check("drop", 0.1, BrakeCylinder.power(0.9, new HandleState(true, 0.1, 0, false), 0.05));
    }

    private static void decelerationUsesServiceOrEmergency() {
        check("service", 0.5, BrakeCylinder.deceleration(0.5, new HandleState(true, 0, 0.5, false), 1.0, 1.4));
        check("emergency", 0.7, BrakeCylinder.deceleration(0.5, new HandleState(true, 0, 1, true), 1.0, 1.4));
    }

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) > 1e-9) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " got " + actual);
        }
    }
}
