import cn.jstxjf_.rte.consist.*;
import cn.jstxjf_.rte.physics.HandleState;
import java.util.List;

public class FreeConsistTopologyTest {
    private static final ConsistWorld.Car CAR = new ConsistWorld.Car("test", 10, 20000, true, 12, 0);
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private record Line(boolean reversed) implements TrackGraph {
        public double length(String segment) { return 100; }
        public List<Link> links(String segment, boolean atEnd) {
            if (segment.equals("a") && atEnd) return List.of(new Link("b", !reversed));
            if (segment.equals("b") && atEnd == reversed) return List.of(new Link("a", false));
            return List.of();
        }
        double x(TrackLocation location) {
            return location.segment().equals("a") ? location.offset() : 100 + (reversed ? 100 - location.offset() : location.offset());
        }
        TrackLocation at(double x, boolean forward) {
            return x <= 100 ? new TrackLocation("a", x, forward)
                : new TrackLocation("b", reversed ? 200-x : x-100, forward != reversed);
        }
    }
    public static void main(String[] args) {
        for (boolean reversed : new boolean[]{false,true}) {
            final Line line = new Line(reversed);
            // Use alternate representations of the shared node for the front of the facing train.
            for (boolean headOn : new boolean[]{false,true}) {
                final ConsistWorld world = new ConsistWorld(line);
                final var pusher = world.add(List.of(CAR), line.at(99.98, true), 1);
                final var targetCar = new ConsistWorld.Car("test", 10, 20000, true, 12, 0);
                targetCar.parts().put(PartRules.DOOR_LEFT, 1.0);
                final var target = world.add(List.of(targetCar), headOn
                    ? new TrackLocation("b", reversed ? 100 : 0, reversed)
                    : line.at(110, true), 0);
                final long mover = pusher.carIdentity(0).id();
                final long standing = target.carIdentity(0).id();
                world.step(0.05);
                check(world.consists().size() == 1, "boundary contact couples");
                check(world.find(target.id()) == null, "absorbed consist removed");
                check(pusher.carIdentity(0).id() == standing && pusher.carIdentity(1).id() == mover,
                    "physical identities follow cars through joining");
                check(pusher.carIdentity(0).reversed() == headOn, "front/rear orientation classified at alternate segment endpoint");
                check(PartRules.value(pusher.cars().get(0).parts(), headOn ? PartRules.DOOR_RIGHT : PartRules.DOOR_LEFT) == 1
                    && PartRules.value(pusher.cars().get(0).parts(), headOn ? PartRules.DOOR_LEFT : PartRules.DOOR_RIGHT) == 0,
                    "physical door state survives orientation reversal");
                check(Math.abs(line.x(pusher.front()) - 110) < 1e-6
                    && Math.abs(line.x(pusher.rear(line)) - 90) < 1e-6, "no geometry jump or overlap at boundary");
                final ConsistWorld restored = new ConsistWorld(line);
                ConsistCodec.restore(restored, ConsistCodec.toJson(world));
                check(restored.find(pusher.id()).carIdentity(0).reversed() == headOn, "orientation survives persistence");
                final var cut = world.uncouple(pusher.id(), 1);
                check(cut.carIdentity(0).id() == mover && pusher.carIdentity(0).id() == standing, "cut preserves identities");
                check(Math.abs(line.x(cut.front()) - line.x(pusher.rear(line))) < 1e-6, "cut at exact contact point");
            }
            final ConsistWorld separation = new ConsistWorld(line);
            final var lead = separation.add(List.of(CAR,CAR), line.at(110,true), 0);
            final var cut = separation.uncouple(lead.id(),1);
            lead.setHandle(new HandleState(false, 1, 0, false));
            for(int i=0;i<80;i++) separation.step(0.05);
            check(separation.consists().size()==2, "separating from touching cut does not recouple");
            check(line.x(lead.rear(line)) > line.x(cut.front())+0.1, "moving away opens a real gap");
            final ConsistWorld backing = new ConsistWorld(line);
            final var back = backing.add(List.of(CAR), line.at(110.02,true), -1);
            final var hit = backing.add(List.of(CAR), new TrackLocation("a",100,true),0);
            final long hitId = hit.carIdentity(0).id();
            backing.step(.05);
            check(backing.consists().size()==1 && back.carIdentity(1).id()==hitId && !back.carIdentity(1).reversed(), "rear to front contact joins in correct order");
            check(Math.abs(line.x(back.front())-110)<1e-6 && Math.abs(line.x(back.rear(line))-90)<1e-6, "reverse contact preserves geometry");
        }
        System.out.println("FreeConsistTopologyTest passed");
    }
}
