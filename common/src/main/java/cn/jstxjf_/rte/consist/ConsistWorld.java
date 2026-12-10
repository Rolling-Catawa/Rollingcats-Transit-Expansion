package cn.jstxjf_.rte.consist;

import cn.jstxjf_.rte.physics.BrakeCylinder;
import cn.jstxjf_.rte.physics.HandleState;
import cn.jstxjf_.rte.physics.TrainDynamics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ConsistWorld {

    public static final double COUPLING_SPEED = 5 / 3.6;
    public static final double RESTITUTION = 0.3;
    private static final double MATCH = 1e-6;

    private TrackGraph graph;
    private final List<FreeConsist> consists = new ArrayList<>();
    private long nextId = 1;

    public ConsistWorld(TrackGraph graph) {
        this.graph = graph;
    }

    public void setGraph(TrackGraph graph) {
        this.graph = graph;
    }

    public TrackGraph graph() {
        return graph;
    }

    public FreeConsist add(List<Car> cars, TrackLocation front, double speed) {
        return add(nextId, cars, front, speed, Traits.DEFAULT);
    }

    public FreeConsist add(List<Car> cars, TrackLocation front, double speed, Traits traits) {
        return add(nextId, cars, front, speed, traits);
    }

    public FreeConsist add(long id, List<Car> cars, TrackLocation front, double speed, Traits traits) {
        nextId = Math.max(nextId, id + 1);
        final FreeConsist consist = new FreeConsist(id, cars, front, speed, traits);
        consists.add(consist);
        return consist;
    }

    public List<FreeConsist> consists() {
        return Collections.unmodifiableList(new ArrayList<>(consists));
    }

    public FreeConsist find(long id) {
        for (final FreeConsist consist : consists) {
            if (consist.id == id) {
                return consist;
            }
        }
        return null;
    }

    public boolean remove(long id) {
        return consists.removeIf(consist -> consist.id == id);
    }

    public FreeConsist uncouple(long id, int index) {
        final FreeConsist consist = find(id);
        if (consist == null || index <= 0 || index >= consist.cars.size()) {
            return null;
        }
        final List<Car> leading = List.copyOf(consist.cars.subList(0, index));
        final List<Car> trailing = List.copyOf(consist.cars.subList(index, consist.cars.size()));
        final TrackLocation cutFront = TrackWalker.advance(graph, consist.front, -length(leading)).location();
        consist.cars = leading;
        final FreeConsist cut = new FreeConsist(nextId++, trailing, cutFront, consist.speed, consist.traits);
        consists.add(cut);
        return cut;
    }

    public void step(double seconds) {
        for (final FreeConsist consist : new ArrayList<>(consists)) {
            if (consists.contains(consist)) {
                stepOne(consist, seconds);
            }
        }
    }

    private void stepOne(FreeConsist consist, double seconds) {
        consist.updateEffort(seconds);
        final TrackLocation middle = TrackWalker.advance(graph, consist.front, -consist.length() / 2).location();
        final double grade = graph.grade(middle.segment(), middle.offset(), middle.forward());
        final double radius = graph.radius(middle.segment(), middle.offset());
        final double share = consist.direction == 0 ? 0 : consist.powerShare;
        final double speed = consist.direction < 0
            ? -TrainDynamics.step(consist.dynamics(), -consist.speed, share, consist.brake, -grade, radius, seconds)
            : TrainDynamics.step(consist.dynamics(), consist.speed, share, consist.brake, grade, radius, seconds);
        final double move = speed * seconds;
        if (move == 0) {
            consist.speed = speed;
            return;
        }
        final boolean ahead = move > 0;
        final TrackLocation lead = ahead ? consist.front : consist.rear(graph).reversed();
        FreeConsist hit = null;
        double gap = Double.POSITIVE_INFINITY;
        for (final FreeConsist other : consists) {
            if (other == consist) {
                continue;
            }
            final double otherGap = TrackWalker.gapAhead(graph, lead, Math.abs(move) + 1, spansOf(other));
            if (otherGap < gap) {
                gap = otherGap;
                hit = other;
            }
        }
        if (hit == null || Math.abs(move) <= gap) {
            final TrackWalker.Move leading = TrackWalker.advance(graph, lead, Math.abs(move));
            final double allowed = ahead ? leading.travelled() : -leading.travelled();
            final TrackWalker.Move result = TrackWalker.advance(graph, consist.front, allowed);
            consist.front = result.location();
            consist.speed = leading.blocked() || result.blocked() ? 0 : speed;
            return;
        }
        consist.front = TrackWalker.advance(graph, consist.front, ahead ? gap : -gap).location();
        final TrackLocation contact = TrackWalker.advance(graph, lead, gap).location();
        final boolean hitFront = same(contact, hit.front);
        final boolean sameDirection = !hitFront;
        final double ours = Math.abs(speed);
        final double theirs = sameDirection == ahead ? hit.speed : -hit.speed;
        final double theirsAlongMotion = ahead ? theirs : -theirs;
        final double closing = ours - theirsAlongMotion;
        if (closing <= 0) {
            consist.speed = speed;
            return;
        }
        final double massA = consist.mass();
        final double massB = hit.mass();
        if (closing <= COUPLING_SPEED) {
            final double shared = (massA * ours + massB * theirsAlongMotion) / (massA + massB);
            couple(consist, hit, ahead, hitFront, shared);
        } else {
            final double momentum = massA * ours + massB * theirsAlongMotion;
            final double ourAfter = (momentum - massB * RESTITUTION * closing) / (massA + massB);
            final double theirAfter = (momentum + massA * RESTITUTION * closing) / (massA + massB);
            consist.speed = ahead ? ourAfter : -ourAfter;
            final double theirSigned = ahead ? theirAfter : -theirAfter;
            hit.speed = sameDirection == ahead ? theirSigned : -theirSigned;
        }
    }

    private void couple(FreeConsist consist, FreeConsist hit, boolean ahead, boolean hitFront, double sharedSpeed) {
        final List<Car> theirs = new ArrayList<>(hit.cars);
        final List<Car> joined = new ArrayList<>();
        if (ahead) {
            if (hitFront) {
                Collections.reverse(theirs);
            }
            joined.addAll(theirs);
            joined.addAll(consist.cars);
            consist.front = hitFront ? hit.rear(graph).reversed() : hit.front;
            consist.speed = sharedSpeed;
        } else {
            if (!hitFront) {
                Collections.reverse(theirs);
            }
            joined.addAll(consist.cars);
            joined.addAll(theirs);
            consist.speed = -sharedSpeed;
        }
        consist.traits = Traits.merge(consist.traits, consist.poweredCars(), hit.traits, hit.poweredCars());
        consist.cars = List.copyOf(joined);
        consists.remove(hit);
    }

    private Map<String, List<TrackWalker.Span>> spansOf(FreeConsist consist) {
        final Map<String, List<TrackWalker.Span>> spans = new HashMap<>();
        for (final TrackWalker.Span span : TrackWalker.spans(graph, consist.front, consist.length())) {
            spans.computeIfAbsent(span.segment(), ignored -> new ArrayList<>()).add(span);
        }
        return spans;
    }

    private static boolean same(TrackLocation a, TrackLocation b) {
        return a.segment().equals(b.segment()) && Math.abs(a.offset() - b.offset()) < MATCH;
    }

    private static double length(List<Car> cars) {
        double length = 0;
        for (final Car car : cars) {
            length += car.length();
        }
        return length;
    }

    public record Car(String type, double length, double mass, boolean powered, long sidingId, int carIndex, Map<String, Double> parts) {

        public Car {
            parts = parts == null ? new java.util.LinkedHashMap<>() : parts;
        }

        public Car(String type, double length, double mass, boolean powered, long sidingId, int carIndex) {
            this(type, length, mass, powered, sidingId, carIndex, null);
        }

        public Car(String type, double length, double mass, boolean powered) {
            this(type, length, mass, powered, 0, -1);
        }
    }

    public record Traits(double tractionPerPoweredCar, double powerPerPoweredCar, double serviceBrake, double emergencyBrake) {

        public static final Traits DEFAULT = new Traits(70000, 800000, 1.0, 1.4);

        static Traits merge(Traits a, int poweredA, Traits b, int poweredB) {
            final int total = poweredA + poweredB;
            if (total == 0) {
                return a;
            }
            return new Traits((a.tractionPerPoweredCar * poweredA + b.tractionPerPoweredCar * poweredB) / total,
                (a.powerPerPoweredCar * poweredA + b.powerPerPoweredCar * poweredB) / total,
                Math.min(a.serviceBrake, b.serviceBrake), Math.min(a.emergencyBrake, b.emergencyBrake));
        }
    }

    public static final class FreeConsist {

        private final long id;
        private List<Car> cars;
        private TrackLocation front;
        private double speed;
        private double powerShare;
        private double brake;
        private double cylinder;
        private HandleState handle = HandleState.NEUTRAL;
        private int direction = 1;
        private Traits traits;

        private FreeConsist(long id, List<Car> cars, TrackLocation front, double speed, Traits traits) {
            this.id = id;
            this.cars = List.copyOf(cars);
            this.front = front;
            this.speed = speed;
            this.traits = traits;
        }

        public long id() {
            return id;
        }

        public List<Car> cars() {
            return cars;
        }

        public TrackLocation front() {
            return front;
        }

        public double speed() {
            return speed;
        }

        public double powerShare() {
            return powerShare;
        }

        public double brake() {
            return brake;
        }

        public Traits traits() {
            return traits;
        }

        public HandleState handle() {
            return handle;
        }

        public void setHandle(HandleState value) {
            handle = value == null ? HandleState.NEUTRAL : value;
        }

        public double cylinder() {
            return cylinder;
        }

        public void setCylinder(double pressure) {
            cylinder = Math.max(0, Math.min(1, pressure));
            brake = BrakeCylinder.deceleration(cylinder, handle, traits.serviceBrake(), traits.emergencyBrake());
        }

        public double appliedPower() {
            return powerShare;
        }

        public double tractionForce() {
            return TrainDynamics.traction(dynamics(), Math.abs(speed), direction == 0 ? 0 : powerShare);
        }

        public double brakeForce() {
            return brake * mass();
        }

        public double appliedBrakeShare() {
            return cylinder;
        }

        void setAppliedPower(double share) {
            powerShare = Math.max(0, Math.min(1, share));
        }

        void updateEffort(double seconds) {
            cylinder = BrakeCylinder.pressure(cylinder, handle, seconds);
            powerShare = BrakeCylinder.power(powerShare, handle, seconds);
            brake = BrakeCylinder.deceleration(cylinder, handle, traits.serviceBrake(), traits.emergencyBrake());
        }

        public int direction() {
            return direction;
        }

        public void setDirection(int value) {
            direction = Integer.signum(value);
        }

        public double length() {
            return ConsistWorld.length(cars);
        }

        public double mass() {
            double mass = 0;
            for (final Car car : cars) {
                mass += car.mass();
            }
            return mass;
        }

        public int poweredCars() {
            int powered = 0;
            for (final Car car : cars) {
                if (car.powered()) {
                    powered++;
                }
            }
            return powered;
        }

        public TrackLocation rear(TrackGraph graph) {
            return TrackWalker.advance(graph, front, -length()).location();
        }

        TrainDynamics.Consist dynamics() {
            final int count = Math.max(1, cars.size());
            final TrainDynamics.Consist base = TrainDynamics.Consist.fromMass(count, poweredCars(), mass() / count, 1.0, 25);
            return new TrainDynamics.Consist(base.cars(), base.poweredCars(), base.carMass(), traits.tractionPerPoweredCar, traits.powerPerPoweredCar,
                base.davisA(), base.davisB(), base.davisC(), base.curveFactor());
        }
    }
}
