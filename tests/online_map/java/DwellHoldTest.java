import cn.jstxjf_.rte.web.core.DwellHold;

public class DwellHoldTest {

    public static void main(String[] args) {
        check(DwellHold.doorCloseTime(15000) == 10800, "a long dwell closes the doors 4.2 s before the end");
        check(DwellHold.doorCloseTime(6000) == 3000, "a short dwell closes the doors halfway");

        check(DwellHold.heldElapsed(15000, 2000, 50) == 2000, "a held train keeps counting until the doors would close");
        check(DwellHold.heldElapsed(15000, 14000, 50) == 10749, "a held train is wound back so its doors stay open");
        check(!DwellHold.forceDoors(15000, 50), "a normal dwell opens the doors by itself");

        check(DwellHold.heldElapsed(1500, 1400, 50) == 1400, "a short dwell is not wound back below the door delay");
        check(DwellHold.forceDoors(1500, 50), "a dwell too short to open the doors needs them opened while held");
        check(DwellHold.forceDoors(2000, 50), "two seconds is still too short for the doors to open while held");
        check(!DwellHold.forceDoors(2200, 50), "a dwell that reaches the door delay needs no help");
        System.out.println("DwellHoldTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
