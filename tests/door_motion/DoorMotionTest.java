import cn.jstxjf_.rte.consist.DoorMotion;

public final class DoorMotionTest {

    private static int failures;

    public static void main(String[] args) {
        check("opens at the MTR rate", 0.05, DoorMotion.step(0, true, 160));
        check("closes at the MTR rate", 0.45, DoorMotion.step(0.5, false, 160));
        check("stays fully open", 1, DoorMotion.step(0.99, true, 200));
        check("stays fully closed", 0, DoorMotion.step(0.01, false, 200));
        check("long frame gaps are capped", DoorMotion.MAX_STEP_MILLIS / DoorMotion.FULL_TRAVEL_MILLIS, DoorMotion.step(0, true, 60000));
        check("negative time does nothing", 0.3, DoorMotion.step(0.3, true, -50));
        check("open door keeps the MTR door cooldown armed", 2, DoorMotion.cooldown(0.4));
        check("barely open door still counts as open", 2, DoorMotion.cooldown(0.001));
        check("closed door clears the cooldown", 0, DoorMotion.cooldown(0));
        if (failures > 0) {
            System.out.println("DoorMotionTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("DoorMotionTest OK");
    }

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) > 1e-9) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " got " + actual);
        }
    }
}
