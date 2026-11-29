import cn.jstxjf_.rte.consist.ConsistWorld;
import cn.jstxjf_.rte.consist.TrackGraph;
import cn.jstxjf_.rte.consist.TrackLocation;
import cn.jstxjf_.rte.physics.HandleState;

import java.util.List;

public final class ConsistHandleTest {

    private static int failures;

    public static void main(String[] args) {
        expertBrakeBuildsUpOverTime();
        simpleBrakeIsImmediate();
        coupledConsistKeepsMoverHandle();
        uncoupledCutIsNeutral();
        if (failures > 0) {
            System.out.println("ConsistHandleTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("ConsistHandleTest OK");
    }

    private static final TrackGraph LINE = new TrackGraph() {
        @Override
        public double length(String segment) {
            return 1000;
        }

        @Override
        public List<Link> links(String segment, boolean atEnd) {
            return List.of();
        }
    };

    private static List<ConsistWorld.Car> cars(int count) {
        final java.util.List<ConsistWorld.Car> list = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(new ConsistWorld.Car("test", 20, 30000, true));
        }
        return list;
    }

    private static void expertBrakeBuildsUpOverTime() {
        final ConsistWorld world = new ConsistWorld(LINE);
        final ConsistWorld.FreeConsist consist = world.add(cars(1), new TrackLocation("a", 500, true), 0);
        consist.setHandle(new HandleState(true, 0, 1, false));
        world.step(0.05);
        checkTrue("expert cylinder partial " + consist.cylinder(), consist.cylinder() > 0 && consist.cylinder() < 0.05);
    }

    private static void simpleBrakeIsImmediate() {
        final ConsistWorld world = new ConsistWorld(LINE);
        final ConsistWorld.FreeConsist consist = world.add(cars(1), new TrackLocation("a", 500, true), 0);
        consist.setHandle(new HandleState(false, 0, 1, false));
        world.step(0.05);
        check("simple cylinder", 1.0, consist.cylinder());
    }

    private static void coupledConsistKeepsMoverHandle() {
        final ConsistWorld world = new ConsistWorld(LINE);
        final ConsistWorld.FreeConsist mover = world.add(cars(1), new TrackLocation("a", 500, true), 1);
        final ConsistWorld.FreeConsist other = world.add(cars(1), new TrackLocation("a", 520.02, true), 0);
        mover.setHandle(new HandleState(true, 0.4, 0, false));
        other.setHandle(HandleState.NEUTRAL);
        world.step(0.05);
        check("one consist left", 1, world.consists().size());
        final HandleState kept = world.consists().get(0).handle();
        checkTrue("mover handle kept " + kept, kept.equals(new HandleState(true, 0.4, 0, false)));
    }

    private static void uncoupledCutIsNeutral() {
        final ConsistWorld world = new ConsistWorld(LINE);
        final ConsistWorld.FreeConsist consist = world.add(cars(2), new TrackLocation("a", 500, true), 0);
        consist.setHandle(new HandleState(true, 0.5, 0, false));
        consist.cars().get(1).parts().put("door_left", 1.0);
        final ConsistWorld.FreeConsist cut = world.uncouple(consist.id(), 1);
        checkTrue("parts travel with the cut car", cut.cars().get(0).parts().get("door_left") == 1.0 && consist.cars().get(0).parts().isEmpty());
        checkTrue("cut neutral " + cut.handle(), cut.handle().equals(HandleState.NEUTRAL));
        check("cut cylinder", 0, cut.cylinder());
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
