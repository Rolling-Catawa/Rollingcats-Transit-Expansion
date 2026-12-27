import cn.jstxjf_.rte.physics.TrainDynamics;
import cn.jstxjf_.rte.physics.TrainDynamics.Consist;

public class TrainDynamicsTest {

    private static final double DT = 0.05;
    private static final Consist METRO = new Consist(6, 4, 38000, 70000, 800000, 2500, 30, 7.5);

    public static void main(String[] args) {
        check(run(METRO, 0, 5, 0, 1e9, 10) > run(METRO, 0, 2, 0, 1e9, 10), "more power notches accelerate faster");
        check(run(METRO, 0, 5, 0, 1e9, 10) > 5, "full power from rest gets moving within ten seconds");
        final Consist heavy = new Consist(6, 4, 60000, 70000, 800000, 2500, 30, 7.5);
        check(run(heavy, 0, 5, 0, 1e9, 10) < run(METRO, 0, 5, 0, 1e9, 10), "a heavier train with the same motors accelerates slower");
        final double lowGain = run(METRO, 5, 5, 0, 1e9, 2) - 5;
        final double highGain = run(METRO, 25, 5, 0, 1e9, 2) - 25;
        check(highGain < lowGain, "acceleration falls off at high speed where power, not force, is the limit");

        final double coasted = run(METRO, 20, 0, 0, 1e9, 30);
        check(coasted < 20 && coasted > 15, "coasting on the level loses a little speed to resistance");
        check(run(METRO, 0.5, 0, 0, 1e9, 60) == 0, "a coasting train stops and never rolls backwards on the level");

        check(run(METRO, 0, 0, -0.02, 1e9, 10) > 0.5, "an unbraked train rolls down a falling grade");
        check(run(METRO, 0, 0, 0.02, 1e9, 10) < -0.5, "an unbraked train rolls back down a rising grade");
        check(run(METRO, 0, -7, 0.03, 1e9, 30) == 0, "a fully braked train stays put on a steep grade");
        check(run(METRO, 0, 0, 0.0005, 1e9, 30) == 0, "a very slight grade does not overcome starting resistance");

        final double b1 = stopTime(METRO, 20, -1);
        final double b7 = stopTime(METRO, 20, -7);
        final double eb = stopTime(METRO, 20, TrainDynamics.EMERGENCY);
        check(b7 < b1 && eb < b7, "higher brake steps stop sooner and emergency is the shortest");
        check(Math.abs(b7 - 20 / 1.0) < 3, "full service braking is about one metre per second squared");

        check(run(METRO, 20, 0, 0, 150, 10) < run(METRO, 20, 0, 0, 1e9, 10), "tight curves add resistance");
        check(run(METRO, 30, 5, 0, 1e9, 1) <= 30 + 1.2 * 1 + 1e-9, "acceleration never exceeds what the motors can give");

        final Consist wagon = new Consist(1, 0, 20000, 0, 0, 500, 10, 1);
        check(run(wagon, 0, 5, 0, 1e9, 10) == 0, "an unpowered car ignores power notches");
        check(run(wagon, 0, 0, -0.01, 1e9, 20) > 0.5, "an unpowered car rolls downhill");
        System.out.println("TrainDynamicsTest passed");
    }

    private static double run(Consist consist, double speed, int notch, double grade, double radius, double seconds) {
        double v = speed;
        for (double t = 0; t < seconds - 1e-9; t += DT) {
            v = TrainDynamics.step(consist, v, notch, grade, radius, DT);
        }
        return v;
    }

    private static double stopTime(Consist consist, double speed, int notch) {
        double v = speed;
        double t = 0;
        while (v > 0 && t < 600) {
            v = TrainDynamics.step(consist, v, notch, 0, 1e9, DT);
            t += DT;
        }
        return t;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
