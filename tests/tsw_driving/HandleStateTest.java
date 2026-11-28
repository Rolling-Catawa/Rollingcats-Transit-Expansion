import cn.jstxjf_.rte.physics.HandleState;

public final class HandleStateTest {

    private static int failures;

    public static void main(String[] args) {
        fromLegacyMapsPowerAndServiceBrake();
        fromLegacyDetectsEmergency();
        modeSwitchPreservesIntent();
        drivingPacketRoundTrip();
        legacyNotchApproximatesHandle();
        if (failures > 0) {
            System.out.println("HandleStateTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("HandleStateTest OK");
    }

    private static void fromLegacyMapsPowerAndServiceBrake() {
        check("power", new HandleState(false, 0.6, 0, false), HandleState.fromLegacy(0.6, 0, 1.0, 1.4), 1e-9);
        check("service", new HandleState(false, 0, 0.5, false), HandleState.fromLegacy(0, 0.5, 1.0, 1.4), 1e-9);
    }

    private static void fromLegacyDetectsEmergency() {
        check("emergency", new HandleState(false, 0, 1, true), HandleState.fromLegacy(0, 1.4, 1.0, 1.4), 1e-9);
    }

    private static void modeSwitchPreservesIntent() {
        final HandleState expert = new HandleState(false, 0, 0.3, true).withExpert(true);
        check("to expert", new HandleState(true, 0, 0.3, true), expert, 1e-9);
        checkNumber("back to combined", -0.3, expert.withExpert(false).combined());
    }

    private static void drivingPacketRoundTrip() {
        final HandleState handle = new HandleState(true, 0.37, 0.82, false);
        final int encoded = HandleState.encode(-1, handle);
        checkNumber("cab end", -1, HandleState.cabEnd(encoded));
        check("decoded", handle, HandleState.decode(encoded), 0.005);
        checkNumber("neutral cab end", 1, HandleState.cabEnd(HandleState.encode(1, HandleState.NEUTRAL)));
        check("emergency round trip", new HandleState(false, 0, 1, true), HandleState.decode(HandleState.encode(1, new HandleState(false, 0, 1, true))), 0.005);
    }

    private static void legacyNotchApproximatesHandle() {
        checkNumber("neutral notch", 0, HandleState.NEUTRAL.legacyNotch());
        checkNumber("full power notch", 5, new HandleState(true, 1, 0, false).legacyNotch());
        checkNumber("low power notch", 1, new HandleState(false, 0.05, 0, false).legacyNotch());
        checkNumber("half brake notch", -4, new HandleState(false, 0, 0.5, false).legacyNotch());
        checkNumber("light brake notch", -1, new HandleState(false, 0, 0.01, false).legacyNotch());
        checkNumber("emergency notch", -8, new HandleState(false, 0, 1, true).legacyNotch());
        checkNumber("expert brake wins", -7, new HandleState(true, 0.5, 1, false).legacyNotch());
    }

    private static void check(String name, HandleState expected, HandleState actual, double tolerance) {
        final boolean same = expected.expert() == actual.expert() && expected.emergency() == actual.emergency()
            && Math.abs(expected.power() - actual.power()) <= tolerance && Math.abs(expected.brake() - actual.brake()) <= tolerance;
        if (!same) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " got " + actual);
        }
    }

    private static void checkNumber(String name, double expected, double actual) {
        if (Math.abs(expected - actual) > 1e-9) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " got " + actual);
        }
    }
}
