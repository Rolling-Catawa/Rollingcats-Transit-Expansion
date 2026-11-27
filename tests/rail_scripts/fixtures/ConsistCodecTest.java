import cn.jstxjf_.rte.consist.ConsistCodec;
import cn.jstxjf_.rte.consist.ConsistWorld;
import cn.jstxjf_.rte.consist.TrackGraph;
import cn.jstxjf_.rte.consist.TrackLocation;

import java.util.List;

public class ConsistCodecTest {

    public static void main(String[] args) {
        final ConsistWorld world = new ConsistWorld(new Line());
        final ConsistWorld.FreeConsist first = world.add(List.of(new ConsistWorld.Car("loco", 20, 80000, true), new ConsistWorld.Car("van", 12.5, 15000, false, 777, 3)),
            new TrackLocation("abc", 42.5, false), -1.25);
        first.setPower(0.4);
        first.setBrake(0.7);
        first.setDirection(-1);
        world.add(9, List.of(new ConsistWorld.Car("wagon", 15, 20000, false)), new TrackLocation("def", 3, true), 0, new ConsistWorld.Traits(60000, 700000, 0.9, 1.3));

        final ConsistWorld restored = new ConsistWorld(new Line());
        ConsistCodec.restore(restored, ConsistCodec.toJson(world));
        check(restored.consists().size() == 2, "every consist is restored");
        final ConsistWorld.FreeConsist copy = restored.find(first.id());
        check(copy != null && copy.cars().equals(first.cars()), "cars are restored in order");
        check(copy.cars().get(1).sidingId() == 777 && copy.cars().get(1).carIndex() == 3, "each car remembers which depot car it came from");
        check(copy.front().equals(first.front()), "the position and facing are restored");
        check(copy.speed() == -1.25 && copy.powerShare() == 0.4 && copy.brake() == 0.7 && copy.direction() == -1, "speed and controls are restored");
        check(restored.find(9).traits().equals(new ConsistWorld.Traits(60000, 700000, 0.9, 1.3)), "traction and brake settings are restored");
        check(restored.add(List.of(new ConsistWorld.Car("x", 1, 1, false)), new TrackLocation("abc", 0, true), 0).id() > 9, "new consists get ids after the restored ones");

        final ConsistWorld empty = new ConsistWorld(new Line());
        ConsistCodec.restore(empty, "not json");
        check(empty.consists().isEmpty(), "damaged data restores nothing");
        System.out.println("ConsistCodecTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class Line implements TrackGraph {

        @Override
        public double length(String segment) {
            return 100;
        }

        @Override
        public List<Link> links(String segment, boolean atEnd) {
            return List.of();
        }
    }
}
