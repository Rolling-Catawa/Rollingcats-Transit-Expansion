import cn.jstxjf_.rte.physics.TrackGeometry;
import cn.jstxjf_.rte.physics.TrainDynamics;
import cn.jstxjf_.rte.physics.TrainDynamics.Consist;

public class TrackGeometryTest {

    public static void main(String[] args) {
        check(near(TrackGeometry.grade(0, 0, 0, 100, 2, 0), 0.02), "a 2 m rise over 100 m is a 2 percent grade");
        check(near(TrackGeometry.grade(0, 5, 0, 0, 3, 50), -0.04), "falling track has a negative grade");
        check(TrackGeometry.grade(0, 0, 0, 0, 0, 0) == 0, "coincident points give a level grade");

        check(TrackGeometry.radius(0, 0, 100, 0, 200, 0) > 1e6, "straight track has no finite radius");
        final double r = 300;
        final double a = 0.2;
        final double measured = TrackGeometry.radius(r * Math.cos(-a), r * Math.sin(-a), r, 0, r * Math.cos(a), r * Math.sin(a));
        check(Math.abs(measured - r) < 0.5, "three points on a 300 m circle measure a 300 m radius");

        final Consist consist = Consist.fromSettings(6, 6, 120, 1.0, 25);
        check(consist.mass() > 0, "a consist built from depot settings has mass");
        final double startAcceleration = (TrainDynamics.step(consist, 0, 1.0, 0, 0, 1e9, 1.0));
        check(Math.abs(startAcceleration - 1.0) < 0.15, "full power starts at the depot acceleration setting");
        double v = 20;
        double t = 0;
        while (v > 0 && t < 100) {
            v = TrainDynamics.step(consist, v, 0, 1.0, 0, 1e9, 0.05);
            t += 0.05;
        }
        check(Math.abs(t - 20) < 2.5, "full service braking follows the depot deceleration setting");
        check(TrainDynamics.step(consist, 10, 1.4, 0, 0, 1e9, 1) > TrainDynamics.step(consist, 10, 1.0, 0, 0, 1e9, 1), "notches above 100 percent give more power");
        System.out.println("TrackGeometryTest passed");
    }

    private static boolean near(double value, double expected) {
        return Math.abs(value - expected) < 1e-9;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
