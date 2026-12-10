import cn.jstxjf_.rte.consist.ConsistWorld;
import cn.jstxjf_.rte.physics.HandleState;
import cn.jstxjf_.rte.consist.ConsistWorld.Car;
import cn.jstxjf_.rte.consist.ConsistWorld.FreeConsist;
import cn.jstxjf_.rte.consist.TrackGraph;
import cn.jstxjf_.rte.consist.TrackLocation;

import java.util.List;
import java.util.Map;

public class ConsistWorldTest {

    private static final Car WAGON = new Car("wagon", 15, 20000, false);
    private static final Car LOCO = new Car("loco", 20, 80000, true);

    public static void main(String[] args) {
        final Line flat = new Line(1000, 0);

        final ConsistWorld rolling = new ConsistWorld(new Line(1000, -0.01));
        final FreeConsist downhill = rolling.add(List.of(WAGON), new TrackLocation("line", 100, true), 0);
        run(rolling, 30);
        check(downhill.speed() > 1 && downhill.front().offset() > 110, "an unbraked wagon rolls down a falling grade");
        run(rolling, 600);
        check(downhill.speed() == 0 && downhill.front().offset() == 1000, "it stops at the buffer at the end of the line");

        final ConsistWorld gentle = new ConsistWorld(flat);
        final FreeConsist pusher = gentle.add(List.of(LOCO), new TrackLocation("line", 100, true), 1.2);
        final FreeConsist standing = gentle.add(List.of(WAGON, WAGON), new TrackLocation("line", 160, true), 0);
        runUntilJoined(gentle, 120);
        check(gentle.consists().size() == 1, "a slow approach couples the two consists into one");
        final FreeConsist joined = gentle.consists().get(0);
        check(joined.cars().equals(List.of(WAGON, WAGON, LOCO)), "the cars ahead come first and the pushing loco last");
        check(joined.speed() > 0.4 && joined.speed() < 0.8, "the coupled consist keeps the shared momentum");
        check(gentle.find(pusher.id()) != null || gentle.find(standing.id()) != null, "the coupled consist keeps one of the original ids");

        final ConsistWorld headOn = new ConsistWorld(flat);
        headOn.add(List.of(LOCO), new TrackLocation("line", 100, true), 1.3);
        headOn.add(List.of(WAGON, new Car("van", 12, 15000, false)), new TrackLocation("line", 140, false), 0);
        runUntilJoined(headOn, 120);
        check(headOn.consists().size() == 1, "meeting head on at low speed also couples");
        check(headOn.consists().get(0).cars().equals(List.of(new Car("van", 12, 15000, false), WAGON, LOCO)), "a consist facing the other way joins in reverse order");

        final ConsistWorld crash = new ConsistWorld(flat);
        final FreeConsist fast = crash.add(List.of(LOCO), new TrackLocation("line", 100, true), 6.0);
        final FreeConsist hit = crash.add(List.of(WAGON), new TrackLocation("line", 150, true), 0);
        run(crash, 12);
        check(crash.consists().size() == 2, "a fast impact does not couple");
        check(hit.speed() > fast.speed() && hit.speed() > 3, "the struck wagon is pushed away faster than the loco follows");
        check(hit.front().offset() - fast.front().offset() >= 15 - 1e-6, "the consists never overlap");

        final ConsistWorld shunt = new ConsistWorld(new Line(1000, 0.005));
        final FreeConsist train = shunt.add(List.of(LOCO, WAGON, WAGON), new TrackLocation("line", 500, true), 0);
        train.setHandle(new HandleState(false, 0, 1, false));
        final FreeConsist cut = shunt.uncouple(train.id(), 1);
        check(train.cars().equals(List.of(LOCO)) && cut.cars().equals(List.of(WAGON, WAGON)), "uncoupling splits the cars at the chosen place");
        check(Math.abs(cut.front().offset() - (500 - 20)) < 1e-9, "the cut cars start right behind the front part");
        check(shunt.uncouple(train.id(), 0) == null && shunt.uncouple(train.id(), 1) == null, "there must be cars on both sides of the cut");
        run(shunt, 30);
        check(train.speed() == 0 && cut.speed() < -0.5, "the braked loco stays while the cut wagons roll back down the grade");
        final ConsistWorld yard = new ConsistWorld(flat);
        final FreeConsist shunter = yard.add(List.of(LOCO), new TrackLocation("line", 500, true), 0);
        shunter.setDirection(-1);
        shunter.setHandle(new HandleState(false, 0.5, 0, false));
        run(yard, 5);
        check(shunter.speed() < -0.5 && shunter.front().offset() < 500, "with the reverser in reverse the loco drives backwards from rest");
        shunter.setHandle(new HandleState(false, 0, 1, false));
        run(yard, 10);
        check(shunter.speed() == 0, "braking stops a reversing loco");
        shunter.setDirection(0);
        shunter.setHandle(new HandleState(false, 1, 0, false));
        run(yard, 5);
        check(shunter.speed() == 0, "in neutral the motors do not drive");

        final ConsistWorld backwards = new ConsistWorld(new Line(1000, 0.01));
        final FreeConsist rollback = backwards.add(List.of(WAGON), new TrackLocation("line", 60, true), 0);
        run(backwards, 600);
        check(rollback.speed() == 0 && Math.abs(rollback.front().offset() - WAGON.length()) < 1e-6,
            "a wagon rolling backwards stops with its rear at the buffer instead of running off the line");

        final ConsistWorld deadEnd = new ConsistWorld(flat);
        final FreeConsist reversing = deadEnd.add(List.of(LOCO), new TrackLocation("line", 60, true), 0);
        reversing.setDirection(-1);
        reversing.setHandle(new HandleState(false, 1, 0, false));
        run(deadEnd, 120);
        check(reversing.speed() == 0 && Math.abs(reversing.front().offset() - LOCO.length()) < 1e-6,
            "driving in reverse at full power stops with the rear at the end of the track");
        System.out.println("ConsistWorldTest passed");
    }

    private static void run(ConsistWorld world, double seconds) {
        for (double t = 0; t < seconds; t += 0.05) {
            world.step(0.05);
        }
    }

    private static void runUntilJoined(ConsistWorld world, double seconds) {
        for (double t = 0; t < seconds && world.consists().size() > 1; t += 0.05) {
            world.step(0.05);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private record Line(double length, double grade) implements TrackGraph {

        @Override
        public double length(String segment) {
            return length;
        }

        @Override
        public List<Link> links(String segment, boolean atEnd) {
            return List.of();
        }

        @Override
        public double grade(String segment, double offset, boolean forward) {
            return forward ? grade : -grade;
        }
    }
}
