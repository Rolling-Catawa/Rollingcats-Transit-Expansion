import cn.jstxjf_.rte.consist.ConsistCodec;
import cn.jstxjf_.rte.consist.ConsistWorld;
import cn.jstxjf_.rte.consist.TrackGraph;
import cn.jstxjf_.rte.consist.TrackLocation;
import cn.jstxjf_.rte.physics.HandleState;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.List;

public class ConsistCodecTest {

    public static void main(String[] args) {
        final ConsistWorld world = new ConsistWorld(new Line());
        final ConsistWorld.FreeConsist first = world.add(List.of(new ConsistWorld.Car("loco", 20, 80000, true), new ConsistWorld.Car("van", 12.5, 15000, false, 777, 3)),
            new TrackLocation("abc", 42.5, false), -1.25);
        first.setHandle(new HandleState(true, 0.4, 0.7, false));
        first.setCylinder(0.35);
        first.setDirection(-1);
        first.cars().get(1).parts().put("pantograph", 0.0);
        first.cars().get(1).parts().put("wiper", 2.0);
        world.add(9, List.of(new ConsistWorld.Car("wagon", 15, 20000, false)), new TrackLocation("def", 3, true), 0, new ConsistWorld.Traits(60000, 700000, 0.9, 1.3));

        final ConsistWorld restored = new ConsistWorld(new Line());
        ConsistCodec.restore(restored, ConsistCodec.toJson(world));
        check(restored.consists().size() == 2, "every consist is restored");
        final ConsistWorld.FreeConsist copy = restored.find(first.id());
        check(copy != null && copy.cars().equals(first.cars()), "cars are restored in order");
        check(copy.cars().get(1).sidingId() == 777 && copy.cars().get(1).carIndex() == 3, "each car remembers which depot car it came from");
        check(copy.front().equals(first.front()), "the position and facing are restored");
        check(copy.cars().get(1).parts().equals(java.util.Map.of("pantograph", 0.0, "wiper", 2.0)) && copy.cars().get(0).parts().isEmpty(), "each car keeps its own part states");
        check(copy.speed() == -1.25 && copy.direction() == -1, "speed and direction are restored");
        check(copy.handle().equals(first.handle()), "the handle positions and mode are restored");
        check(copy.cylinder() == 0.35 && copy.brake() == first.brake(), "the brake cylinder is restored");
        check(restored.find(9).traits().equals(new ConsistWorld.Traits(60000, 700000, 0.9, 1.3)), "traction and brake settings are restored");
        check(restored.add(List.of(new ConsistWorld.Car("x", 1, 1, false)), new TrackLocation("abc", 0, true), 0).id() > 9, "new consists get ids after the restored ones");

        final JsonArray legacy = JsonParser.parseString(ConsistCodec.toJson(world)).getAsJsonArray();
        for (int i = 0; i < legacy.size(); i++) {
            final JsonObject consist = legacy.get(i).getAsJsonObject();
            consist.remove("handle");
            consist.remove("cylinder");
            consist.addProperty("power", 0);
            consist.addProperty("brake", consist.get("serviceBrake").getAsDouble() * 0.5);
        }
        final ConsistWorld old = new ConsistWorld(new Line());
        ConsistCodec.restore(old, legacy.toString());
        final ConsistWorld.FreeConsist oldCopy = old.find(first.id());
        check(oldCopy != null && !oldCopy.handle().expert() && Math.abs(oldCopy.handle().brake() - 0.5) < 1e-9, "saves from before handles load as a simple handle at the same brake");
        check(Math.abs(oldCopy.cylinder() - 0.5) < 1e-9, "saves from before handles keep their brake applied");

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
