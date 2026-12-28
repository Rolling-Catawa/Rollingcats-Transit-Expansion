import cn.jstxjf_.rte.physics.HandleControl;
import cn.jstxjf_.rte.physics.HandleState;

public final class HandleControlTest {

    private static int failures;

    public static void main(String[] args) {
        check("power", new HandleState(true, 0.42, 0, false), HandleControl.apply(new HandleState(true, 0, 0, false), HandleControl.POWER, 42, 3));
        check("emergency", new HandleState(true, 0, 1, true), HandleControl.apply(new HandleState(true, 0, 0, false), HandleControl.BRAKE, 101, 3));
        check("leave emergency", new HandleState(true, 0, 0.5, false), HandleControl.apply(new HandleState(true, 0, 1, true), HandleControl.BRAKE, 50, 3));
        check("mode refused while moving", new HandleState(false, 0, 0, false), HandleControl.apply(new HandleState(false, 0, 0, false), HandleControl.HANDLE_MODE, 1, 0.5));
        check("mode at standstill", new HandleState(true, 0, 0, false), HandleControl.apply(new HandleState(false, 0, 0, false), HandleControl.HANDLE_MODE, 1, 0));
        check("simple brake clears power", new HandleState(false, 0, 0.3, false), HandleControl.apply(new HandleState(false, 0.2, 0, false), HandleControl.BRAKE, 30, 0));
        check("simple power clears brake", new HandleState(false, 0.2, 0, false), HandleControl.apply(new HandleState(false, 0, 0.3, false), HandleControl.POWER, 20, 0));
        check("expert keeps other lever", new HandleState(true, 0.2, 0.3, false), HandleControl.apply(new HandleState(true, 0, 0.3, false), HandleControl.POWER, 20, 0));
        if (failures > 0) {
            System.out.println("HandleControlTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("HandleControlTest OK");
    }

    private static void check(String name, HandleState expected, HandleState actual) {
        final boolean same = expected.expert() == actual.expert() && expected.emergency() == actual.emergency()
            && Math.abs(expected.power() - actual.power()) <= 1e-9 && Math.abs(expected.brake() - actual.brake()) <= 1e-9;
        if (!same) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " got " + actual);
        }
    }
}
