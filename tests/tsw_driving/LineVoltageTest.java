import cn.jstxjf_.rte.physics.LineVoltage;

public final class LineVoltageTest {

    private static int failures;

    public static void main(String[] args) {
        near("no load", 1500, LineVoltage.METRO.voltage(0), 1e-9);
        near("no load on the main line", 27500, LineVoltage.MAINLINE.voltage(0), 1e-9);
        final double load = LineVoltage.power(300000, 0, 40);
        final double loaded = LineVoltage.METRO.voltage(load);
        check("traction lowers the voltage", loaded < 1480 && loaded > 1300);
        near("the drop matches the current", 1500 - loaded, LineVoltage.METRO.current(load) * 0.03, 1e-6);
        final double braking = LineVoltage.power(0, 300000, 60);
        check("regenerative braking feeds back", braking < 0 && LineVoltage.METRO.voltage(braking) > 1500 && LineVoltage.METRO.current(braking) < 0);
        check("no feedback at a standstill", LineVoltage.power(0, 300000, 0) == 0);
        check("the voltage never collapses", LineVoltage.METRO.voltage(1e9) == 1500 * 0.67);
        near("unknown forces keep the no-load voltage", 1500, LineVoltage.METRO.voltage(LineVoltage.power(Double.NaN, Double.NaN, 60)), 1e-9);
        if (failures > 0) {
            System.out.println("LineVoltageTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("LineVoltageTest OK");
    }

    private static void near(String name, double expected, double actual, double tolerance) {
        check(name + " expected " + expected + " got " + actual, Math.abs(expected - actual) <= tolerance);
    }

    private static void check(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
