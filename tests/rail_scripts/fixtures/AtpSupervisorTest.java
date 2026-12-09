import cn.jstxjf_.rte.physics.AtpSupervisor;
import cn.jstxjf_.rte.physics.AtpSupervisor.Level;
import cn.jstxjf_.rte.physics.AtpSupervisor.Target;

import java.util.List;

public class AtpSupervisorTest {

    private static final double KPH = 1 / 3.6;

    public static void main(String[] args) {
        final AtpSupervisor.Result free = AtpSupervisor.evaluate(20, 25, List.of(), 1.0);
        check(free.level() == Level.NORMAL && free.permitted() == 25, "below the line speed with nothing ahead is normal");
        check(AtpSupervisor.evaluate(25 + 3 * KPH, 25, List.of(), 1.0).level() == Level.WARNING, "a few km/h over the permitted speed only warns");
        check(AtpSupervisor.evaluate(25 + 8 * KPH, 25, List.of(), 1.0).level() == Level.INTERVENE, "clearly over the permitted speed applies the service brake");
        check(AtpSupervisor.evaluate(25 + 15 * KPH, 25, List.of(), 1.0).level() == Level.EMERGENCY, "far over the permitted speed applies the emergency brake");

        final AtpSupervisor.Result far = AtpSupervisor.evaluate(20, 30, List.of(new Target(1000, 0)), 1.0);
        check(far.permitted() == 30, "a stop far ahead does not lower the permitted speed yet");
        final AtpSupervisor.Result near = AtpSupervisor.evaluate(20, 30, List.of(new Target(100, 0)), 1.0);
        check(near.permitted() < 20 && near.level() != Level.NORMAL, "a stop close ahead lowers the permitted speed along the braking curve");
        check(near.targetSpeed() == 0 && near.targetDistance() == 100, "the display shows the target that is limiting");

        final AtpSupervisor.Result both = AtpSupervisor.evaluate(15, 30, List.of(new Target(2000, 0), new Target(150, 40 * KPH)), 1.0);
        check(Math.abs(both.targetSpeed() - 40 * KPH) < 1e-9, "the most restrictive target is the one reported");

        final AtpSupervisor.Result passed = AtpSupervisor.evaluate(5, 30, List.of(new Target(-5, 0)), 1.0);
        check(passed.permitted() == 0 && passed.level() == Level.EMERGENCY, "running past a stop target is an emergency");
        check(AtpSupervisor.evaluate(0, 30, List.of(new Target(-5, 0)), 1.0).level() == Level.NORMAL, "a train standing at its target is fine");

        check(AtpSupervisor.evaluate(10, Double.POSITIVE_INFINITY, List.of(), 1.0).permitted() == Double.POSITIVE_INFINITY, "no line speed means no limit");
        check(AtpSupervisor.evaluate(20, 30, List.of(new Target(300, 0)), 0.5).permitted() < AtpSupervisor.evaluate(20, 30, List.of(new Target(300, 0)), 1.0).permitted(), "weaker brakes mean a lower permitted speed");
        System.out.println("AtpSupervisorTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
