package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.consist.ConsistCodec;
import cn.jstxjf_.rte.consist.ConsistWorld;
import cn.jstxjf_.rte.consist.MtrTrackGraph;
import cn.jstxjf_.rte.consist.SwitchStates;
import cn.jstxjf_.rte.consist.TrackLocation;
import cn.jstxjf_.rte.consist.TrackWalker;
import cn.jstxjf_.rte.network.PacketFreeConsists;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.mtr.core.simulation.Simulator;
import org.mtr.core.tool.Vector;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class FreeConsistService {

    public static final double STEP_SECONDS = 0.05;
    private static final int SYNC_INTERVAL = 4;
    private static final int SAVE_INTERVAL = 1200;

    private static final Map<String, Dimension> DIMENSIONS = new ConcurrentHashMap<>();
    private static Path storagePath;
    private static int ticks;

    private FreeConsistService() {
    }

    public static synchronized void bindStorage(Path path) {
        storagePath = path;
        DIMENSIONS.clear();
        try {
            if (!Files.exists(path)) {
                return;
            }
            final JsonObject json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            for (final Map.Entry<String, JsonElement> entry : json.entrySet()) {
                final JsonObject value = entry.getValue().getAsJsonObject();
                final Dimension dimension = dimension(entry.getKey());
                ConsistCodec.restore(dimension.world, value.get("consists").toString());
                dimension.switches = SwitchStates.fromJson(value.get("switches").toString());
            }
        } catch (Exception e) {
            RTE.LOGGER.warn("Failed loading free consists:", e);
        }
    }

    public static synchronized void save() {
        if (storagePath == null) {
            return;
        }
        final JsonObject json = new JsonObject();
        DIMENSIONS.forEach((key, dimension) -> {
            final JsonObject value = new JsonObject();
            value.add("consists", JsonParser.parseString(ConsistCodec.toJson(dimension.world)));
            value.add("switches", JsonParser.parseString(dimension.switches.toJson()));
            json.add(key, value);
        });
        try {
            cn.jstxjf_.rte.util.AtomicFileWriter.writeString(storagePath, json.toString());
        } catch (Exception e) {
            RTE.LOGGER.warn("Failed saving free consists:", e);
        }
    }

    public static void tick(ServerLevel level) {
        FreeConsistDrivers.keepAboard(level);
        final Dimension dimension = DIMENSIONS.get(key(level));
        if (dimension == null) {
            return;
        }
        final Simulator simulator = simulator(level);
        if (simulator == null) {
            return;
        }
        final boolean sync = ++dimension.ticks % SYNC_INTERVAL == 0;
        simulator.run(() -> {
            if (!dimension.world.consists().isEmpty()) {
                if (!ensureGraph(dimension, simulator)) {
                    return;
                }
                dimension.world.step(STEP_SECONDS);
            }
            if (sync) {
                final String snapshot = snapshot(dimension, simulator);
                level.getServer().execute(() -> {
                    final PacketFreeConsists packet = new PacketFreeConsists(key(level), snapshot);
                    for (final ServerPlayer player : level.players()) {
                        cn.jstxjf_.rte.bridge.network.RteNetwork.sendToPlayer(player, packet);
                    }
                });
            }
        });
        if (++ticks % SAVE_INTERVAL == 0) {
            save();
        }
    }

    public static void edit(ServerLevel level, Consumer<Context> action) {
        edit(level, action, true);
    }

    public static void edit(ServerLevel level, Consumer<Context> action, boolean persist) {
        final Simulator simulator = simulator(level);
        if (simulator == null) {
            return;
        }
        final Dimension dimension = dimension(key(level));
        simulator.run(() -> {
            if (ensureGraph(dimension, simulator)) {
                action.accept(new Context(dimension.world, dimension.graph, dimension.switches));
                if (persist) {
                    save();
                }
            }
        });
    }

    private static boolean ensureGraph(Dimension dimension, Simulator simulator) {
        if (dimension.graph == null || dimension.graph.isStale(simulator)) {
            dimension.graph = MtrTrackGraph.build(simulator, dimension.switches);
            dimension.world.setGraph(dimension.graph);
            for (final ConsistWorld.FreeConsist consist : dimension.world.consists()) {
                if (!dimension.graph.contains(consist.front().segment())) {
                    dimension.world.remove(consist.id());
                }
            }
        }
        return true;
    }

    private static String snapshot(Dimension dimension, Simulator simulator) {
        final JsonArray array = new JsonArray();
        for (final ConsistWorld.FreeConsist consist : dimension.world.consists()) {
            final JsonObject json = new JsonObject();
            json.addProperty("id", consist.id());
            json.addProperty("speed", consist.speed());
            json.addProperty("dir", consist.direction());
            final boolean driven = FreeConsistDrivers.isDriven(consist.id());
            final cn.jstxjf_.rte.consist.LookAhead.Result look = driven ? lookAhead(dimension, consist) : null;
            final double limit = look != null ? look.limitKph() : dimension.graph.speedLimitKph(consist.front().segment());
            if (Double.isFinite(limit) && limit > 0) {
                json.addProperty("lim", limit);
            }
            if (look != null) {
                if (Double.isFinite(look.nextLimitKph()) && look.nextLimitKph() > 0) {
                    json.addProperty("nl", look.nextLimitKph());
                    json.addProperty("nld", look.nextLimitDistance());
                }
                if (look.platform() != null) {
                    json.addProperty("ps", look.platform());
                    json.addProperty("psd", look.platformDistance());
                }
                json.addProperty("gr", gradePermille(dimension, consist));
                json.addProperty("ap", consist.appliedPower());
                json.addProperty("ab", consist.appliedBrakeShare());
                json.addProperty("dv", true);
                json.addProperty("ms", consist.mass());
                json.addProperty("tf", consist.tractionForce());
                json.addProperty("bf", consist.brakeForce());
            }
            final cn.jstxjf_.rte.consist.SwitchStates.Approach approach = junctionAhead(dimension, consist);
            if (approach != null) {
                final java.util.List<cn.jstxjf_.rte.consist.SwitchStates.Branch> branches = dimension.graph.branches(approach);
                final cn.jstxjf_.rte.consist.SwitchStates.Branch selected = dimension.switches.select(approach, branches);
                final JsonArray sides = new JsonArray();
                for (final cn.jstxjf_.rte.consist.SwitchStates.Branch branch : branches) {
                    sides.add(branch.side().name());
                }
                json.add("jb", sides);
                json.addProperty("js", branches.indexOf(selected));
                json.addProperty("jd", junctionDistance(dimension, consist));
            }
            final JsonArray cars = new JsonArray();
            TrackLocation carFront = consist.front();
            for (int index = 0; index < consist.cars().size(); index++) {
                final ConsistWorld.Car car = consist.cars().get(index);
                final ConsistWorld.CarIdentity identity = consist.carIdentity(index);
                final TrackLocation carRear = TrackWalker.advance(dimension.graph, carFront, -car.length()).location();
                final Vector a = dimension.graph.position(carFront.segment(), carFront.offset());
                final Vector b = dimension.graph.position(carRear.segment(), carRear.offset());
                final JsonObject carJson = new JsonObject();
                carJson.addProperty("t", car.type());
                carJson.addProperty("p", car.powered());
                final JsonArray points = new JsonArray();
                points.add(a.x());
                points.add(a.y());
                points.add(a.z());
                points.add(b.x());
                points.add(b.y());
                points.add(b.z());
                carJson.add("xyz", points);
                carJson.addProperty("s", car.sidingId());
                carJson.addProperty("i", car.carIndex());
                carJson.addProperty("uid", identity.id());
                carJson.addProperty("rev", identity.reversed());
                if (!car.parts().isEmpty()) {
                    final JsonObject parts = new JsonObject();
                    car.parts().forEach(parts::addProperty);
                    carJson.add("pt", parts);
                }
                final org.mtr.core.data.VehicleCar definition = definition(simulator, car);
                if (definition != null) {
                    final cn.jstxjf_.rte.mixin.VehicleCarAccessor paddings = (cn.jstxjf_.rte.mixin.VehicleCarAccessor) (Object) definition;
                    final JsonArray vc = new JsonArray();
                    vc.add(definition.getLength());
                    vc.add(definition.getWidth());
                    vc.add(definition.getBogie1Position());
                    vc.add(definition.getBogie2Position());
                    vc.add(paddings.rte$getCouplingPadding1());
                    vc.add(paddings.rte$getCouplingPadding2());
                    carJson.add("vc", vc);
                }
                final JsonArray bogies = new JsonArray();
                for (final double distance : bogieDistances(simulator, car)) {
                    final TrackLocation centre = TrackWalker.advance(dimension.graph, carFront, -(identity.reversed() ? car.length() - distance : distance)).location();
                    final TrackLocation ahead = TrackWalker.advance(dimension.graph, centre, BOGIE_SPAN).location();
                    final TrackLocation behind = TrackWalker.advance(dimension.graph, centre, -BOGIE_SPAN).location();
                    for (final TrackLocation point : identity.reversed() ? new TrackLocation[]{behind, ahead} : new TrackLocation[]{ahead, behind}) {
                        final Vector position = dimension.graph.position(point.segment(), point.offset());
                        bogies.add(position.x());
                        bogies.add(position.y());
                        bogies.add(position.z());
                    }
                }
                carJson.add("bg", bogies);
                cars.add(carJson);
                carFront = carRear;
            }
            json.add("cars", cars);
            array.add(json);
        }
        return array.toString();
    }

    public static final double JUNCTION_LOOKAHEAD = 400;
    private static final double THROW_REACH = 8;

    public static void syncSwitches(ServerLevel level, java.util.List<ServerPlayer> targets) {
        edit(level, context -> {
            final String json = switchesJson(context);
            SWITCH_CACHE.put(key(level), json);
            level.getServer().execute(() -> {
                final cn.jstxjf_.rte.network.PacketSwitchView packet = new cn.jstxjf_.rte.network.PacketSwitchView(key(level), json);
                for (final ServerPlayer player : targets == null ? level.players() : targets) {
                    cn.jstxjf_.rte.bridge.network.RteNetwork.sendToPlayer(player, packet);
                }
            });
        });
    }

    private static final Map<String, String> SWITCH_CACHE = new ConcurrentHashMap<>();

    public static String cachedSwitches(String dimension) {
        return SWITCH_CACHE.getOrDefault(dimension, "[]");
    }

    public static void warmSwitches(ServerLevel level) {
        if (!SWITCH_CACHE.containsKey(key(level))) {
            SWITCH_CACHE.put(key(level), "[]");
            syncSwitches(level, java.util.List.of());
        }
    }

    public static void throwFromDispatch(ServerLevel level, long x, long y, long z, Consumer<String> done) {
        if (simulator(level) == null) {
            done.accept("no_simulator");
            return;
        }
        edit(level, context -> {
            final java.util.List<cn.jstxjf_.rte.consist.SwitchStates.Approach> approaches = context.graph().approachesWithChoice(new org.mtr.core.data.Position(x, y, z));
            if (approaches.isEmpty()) {
                done.accept("switch_not_found");
                return;
            }
            for (final cn.jstxjf_.rte.consist.SwitchStates.Approach approach : approaches) {
                final java.util.List<cn.jstxjf_.rte.consist.SwitchStates.Branch> branches = context.graph().branches(approach);
                if (FreeConsistCommand.occupied(context, approach, branches)) {
                    done.accept("switch_occupied");
                    return;
                }
            }
            for (final cn.jstxjf_.rte.consist.SwitchStates.Approach approach : approaches) {
                context.switches().cycle(approach, context.graph().branches(approach), false);
            }
            done.accept(null);
            syncSwitches(level, null);
        });
    }

    public static void throwAt(ServerLevel level, ServerPlayer player, long x, long y, long z) {
        if (player.distanceToSqr(x + 0.5, y + 0.5, z + 0.5) > THROW_REACH * THROW_REACH) {
            return;
        }
        edit(level, context -> {
            final org.mtr.core.data.Position node = new org.mtr.core.data.Position(x, y, z);
            final java.util.List<cn.jstxjf_.rte.consist.SwitchStates.Approach> approaches = context.graph().approachesWithChoice(node);
            if (approaches.isEmpty()) {
                return;
            }
            boolean blocked = false;
            String side = null;
            for (final cn.jstxjf_.rte.consist.SwitchStates.Approach approach : approaches) {
                final java.util.List<cn.jstxjf_.rte.consist.SwitchStates.Branch> branches = context.graph().branches(approach);
                final boolean occupied = FreeConsistCommand.occupied(context, approach, branches);
                if (occupied) {
                    blocked = true;
                } else {
                    context.switches().cycle(approach, branches, false);
                    side = context.switches().select(approach, branches).side().name().toLowerCase(java.util.Locale.ROOT);
                }
            }
            final boolean wasBlocked = blocked;
            final String result = side;
            level.getServer().execute(() -> player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                wasBlocked ? "commands.rte.switch.occupied" : "commands.rte.switch.set", x + " " + y + " " + z,
                result == null ? "" : net.minecraft.network.chat.Component.translatable("gui.rte.consist.side." + result)), true));
            syncSwitches(level, null);
        });
    }

    private static String switchesJson(Context context) {
        final JsonArray array = new JsonArray();
        for (final org.mtr.core.data.Position node : context.graph().junctionNodes()) {
            for (final cn.jstxjf_.rte.consist.SwitchStates.Approach approach : context.graph().approachesWithChoice(node)) {
                final java.util.List<cn.jstxjf_.rte.consist.SwitchStates.Branch> branches = context.graph().branches(approach);
                final cn.jstxjf_.rte.consist.SwitchStates.Branch selected = context.switches().select(approach, branches);
                final JsonObject json = new JsonObject();
                json.addProperty("x", node.getX());
                json.addProperty("y", node.getY());
                json.addProperty("z", node.getZ());
                final JsonArray directions = new JsonArray();
                for (final cn.jstxjf_.rte.consist.SwitchStates.Branch branch : branches) {
                    final double[] direction = context.graph().direction(branch.link());
                    directions.add(direction[0]);
                    directions.add(direction[1]);
                }
                json.add("d", directions);
                json.addProperty("s", branches.indexOf(selected));
                array.add(json);
            }
        }
        return array.toString();
    }


    public static int heading(ConsistWorld.FreeConsist consist) {
        if (consist.direction() != 0) {
            return consist.direction();
        }
        if (Math.abs(consist.speed()) > STANDSTILL_SPEED) {
            return consist.speed() < 0 ? -1 : 1;
        }
        return FreeConsistDrivers.cabEndOf(consist.id()) < 0 ? -1 : 1;
    }

    public static TrackLocation lead(MtrTrackGraph graph, ConsistWorld.FreeConsist consist) {
        final int heading = heading(consist);
        return heading >= 0 ? consist.front() : consist.rear(graph).reversed();
    }

    public static cn.jstxjf_.rte.consist.SwitchStates.Approach junctionAhead(Dimension dimension, ConsistWorld.FreeConsist consist) {
        return junctionAhead(dimension.graph, consist);
    }

    public static cn.jstxjf_.rte.consist.SwitchStates.Approach junctionAhead(MtrTrackGraph graph, ConsistWorld.FreeConsist consist) {
        final TrackWalker.Junction junction = TrackWalker.nextJunction(graph, lead(graph, consist), JUNCTION_LOOKAHEAD);
        return junction == null ? null : new cn.jstxjf_.rte.consist.SwitchStates.Approach(junction.segment(), junction.atEnd());
    }

    private static cn.jstxjf_.rte.consist.LookAhead.Result lookAhead(Dimension dimension, ConsistWorld.FreeConsist consist) {
        final TrackLocation lead = lead(dimension.graph, consist);
        return lead == null ? null : cn.jstxjf_.rte.consist.LookAhead.scan(dimension.graph, dimension.graph, lead, cn.jstxjf_.rte.consist.LookAhead.MAX_DISTANCE);
    }

    private static double gradePermille(Dimension dimension, ConsistWorld.FreeConsist consist) {
        final TrackLocation middle = TrackWalker.advance(dimension.graph, consist.front(), -consist.length() / 2).location();
        final double grade = dimension.graph.grade(middle.segment(), middle.offset(), middle.forward());
        final int heading = heading(consist);
        return (heading >= 0 ? grade : -grade) * 1000;
    }

    private static double junctionDistance(Dimension dimension, ConsistWorld.FreeConsist consist) {
        final TrackWalker.Junction junction = TrackWalker.nextJunction(dimension.graph, lead(dimension.graph, consist), JUNCTION_LOOKAHEAD);
        return junction == null ? -1 : junction.distance();
    }

    private static final double BOGIE_SPAN = 1;
    private static final double STANDSTILL_SPEED = 0.05;

    private static org.mtr.core.data.VehicleCar definition(Simulator simulator, ConsistWorld.Car car) {
        final org.mtr.core.data.Siding siding = car.sidingId() == 0 ? null : simulator.sidingIdMap.get(car.sidingId());
        return siding != null && car.carIndex() >= 0 && car.carIndex() < siding.getVehicleCars().size() ? siding.getVehicleCars().get(car.carIndex()) : null;
    }

    private static double[] bogieDistances(Simulator simulator, ConsistWorld.Car car) {
        final double half = car.length() / 2;
        final org.mtr.core.data.Siding siding = car.sidingId() == 0 ? null : simulator.sidingIdMap.get(car.sidingId());
        if (siding != null && car.carIndex() >= 0 && car.carIndex() < siding.getVehicleCars().size()) {
            final org.mtr.core.data.VehicleCar vehicleCar = siding.getVehicleCars().get(car.carIndex());
            return vehicleCar.hasOneBogie ? new double[]{half + vehicleCar.getBogie1Position()}
                : new double[]{half + vehicleCar.getBogie1Position(), half + vehicleCar.getBogie2Position()};
        }
        return new double[]{half * 0.4, half * 1.6};
    }

    private static Simulator simulator(ServerLevel level) {
        try {
            return cn.jstxjf_.rte.bridge.MtrBridge.simulator(level);
        } catch (Exception e) {
            return null;
        }
    }

    private static Dimension dimension(String key) {
        return DIMENSIONS.computeIfAbsent(key, ignored -> new Dimension());
    }

    public static String key(ServerLevel level) {
        return level.dimension().location().toString();
    }

    public record Context(ConsistWorld world, MtrTrackGraph graph, SwitchStates switches) {
    }

    static final class Dimension {
        private final ConsistWorld world = new ConsistWorld(null);
        private SwitchStates switches = new SwitchStates();
        private MtrTrackGraph graph;
        private int ticks;
    }
}
