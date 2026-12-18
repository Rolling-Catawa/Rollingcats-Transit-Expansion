package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.compat.SidingCompat;
import cn.jstxjf_.rte.mixin.VehicleAccessor;
import cn.jstxjf_.rte.mixin.VehicleDispatchAccessor;
import cn.jstxjf_.rte.web.core.AlertTracker;
import cn.jstxjf_.rte.web.core.DispatchCommand;
import cn.jstxjf_.rte.web.core.DispatchState;
import cn.jstxjf_.rte.web.core.WebAuthStore;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.mtr.core.data.Depot;
import org.mtr.core.data.PathData;
import org.mtr.core.data.Rail;
import org.mtr.core.data.Siding;
import org.mtr.core.data.Vehicle;
import org.mtr.core.simulation.Simulator;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class DispatchService {

    public static final DispatchState STATE = new DispatchState();
    public static final cn.jstxjf_.rte.web.core.CrossingInterlock INTERLOCK = new cn.jstxjf_.rte.web.core.CrossingInterlock();
    private static final java.util.Map<String, java.util.Map<String, java.util.Set<String>>> CROSSINGS = new java.util.concurrent.ConcurrentHashMap<>();

    public static void setCrossings(String dimension, java.util.Map<String, java.util.Set<String>> crossings) {
        CROSSINGS.put(dimension, crossings);
        final java.util.Map<String, java.util.Set<String>> union = new java.util.HashMap<>();
        CROSSINGS.values().forEach(union::putAll);
        INTERLOCK.setCrossings(union);
    }
    private static final Map<String, AlertTracker> ALERTS = new ConcurrentHashMap<>();
    private static final String FILE = "dispatch.json";
    private static final int SAVE_INTERVAL_TICKS = 100;
    private static final int RETAIN_AFTER_TICKS = 600;
    private static final ConcurrentLinkedQueue<Pending> QUEUE = new ConcurrentLinkedQueue<>();
    private static final Map<String, Set<Long>> ALIVE = new ConcurrentHashMap<>();
    private static int lastProcessedTick = -1;
    private static long savedVersion = -1;

    private DispatchService() {
    }

    public static boolean hasVehicleOrders() {
        return STATE.hasVehicleOrders();
    }

    public static boolean needsTrainSnapshots() {
        return cn.jstxjf_.rte.RTEConfig.crossingInterlock || STATE.hasVehicleOrders() || STATE.hasRoutePriorities() || !STATE.customTrips().isEmpty();
    }

    public static double clampSection(Rail rail, double value) {
        if (rail == null || !STATE.hasSectionLimits()) {
            return value;
        }
        final double limit = STATE.sectionLimitMetersPerMillisecond(rail.getHexId());
        return Double.isNaN(limit) ? value : Math.min(value, limit);
    }

    public static CompletableFuture<Outcome> submit(DispatchCommand command, WebAuthStore.Session session) {
        final CompletableFuture<Outcome> future = new CompletableFuture<>();
        if (command.action() != DispatchCommand.Action.PLAN_TRIP) {
            future.thenAccept(outcome -> AuditService.record(session, command, outcome));
        }
        QUEUE.add(new Pending(command, future));
        return future;
    }

    public static AlertTracker alerts(String dimension) {
        return ALERTS.computeIfAbsent(dimension, ignored -> new AlertTracker());
    }

    public static void observeVehicles(String dimension, Set<Long> alive) {
        ALIVE.put(dimension, alive);
    }

    public static void tick(ServerLevel level) {
        final MinecraftServer server = level.getServer();
        final int tick = server.getTickCount();
        if (tick == lastProcessedTick) {
            return;
        }
        lastProcessedTick = tick;
        Pending pending;
        while ((pending = QUEUE.poll()) != null) {
            dispatch(server, pending);
        }
        if (tick % SAVE_INTERVAL_TICKS == 0) {
            if (tick > RETAIN_AFTER_TICKS && !ALIVE.isEmpty()) {
                final Set<Long> alive = new java.util.HashSet<>();
                ALIVE.values().forEach(alive::addAll);
                STATE.retainVehicles(alive, System.currentTimeMillis());
            }
            if (STATE.version() != savedVersion) {
                save();
            }
        }
    }

    static void load() {
        STATE.clear();
        ALERTS.clear();
        ALIVE.clear();
        final String json = WebStorage.read(FILE);
        if (json != null) {
            try {
                STATE.loadJson(json);
            } catch (Exception e) {
                RTE.LOGGER.warn("[WebMap] ignoring unreadable dispatch file: {}", e.toString());
            }
        }
        savedVersion = STATE.version();
    }

    static void save() {
        savedVersion = STATE.version();
        WebStorage.write(FILE, STATE.toJson());
    }

    static void clear() {
        STATE.clear();
        ALERTS.clear();
        ALIVE.clear();
        Pending pending;
        while ((pending = QUEUE.poll()) != null) {
            pending.future.complete(Outcome.failed("server_stopping"));
        }
        lastProcessedTick = -1;
    }

    private static void dispatch(MinecraftServer server, Pending pending) {
        final DispatchCommand command = pending.command;
        try {
            if (command.action() == DispatchCommand.Action.SET_TIME) {
                final long ticks = DispatchCommand.dayTimeTicks(command.value());
                for (final ServerLevel level : server.getAllLevels()) {
                    final long day = level.getDayTime() / 24000 * 24000;
                    level.setDayTime(day + ticks);
                }
                pending.future.complete(Outcome.ok());
                return;
            }
            ServerLevel target = null;
            for (final ServerLevel level : server.getAllLevels()) {
                if (WebSnapshotService.dimensionKey(level).equals(command.dimension())) {
                    target = level;
                }
            }
            if (target == null) {
                pending.future.complete(Outcome.failed("unknown_dimension"));
                return;
            }
            if (command.action().scope == DispatchCommand.Scope.SWITCH) {
                final long[] node = command.switchNode();
                cn.jstxjf_.rte.data.FreeConsistService.throwFromDispatch(target, node[0], node[1], node[2],
                    error -> pending.future.complete(error == null ? Outcome.ok() : Outcome.failed(error)));
                return;
            }
            final Simulator simulator = cn.jstxjf_.rte.bridge.MtrBridge.simulator(target);
            if (simulator == null) {
                pending.future.complete(Outcome.failed("no_simulator"));
                return;
            }
            simulator.run(() -> {
                try {
                    pending.future.complete(execute(simulator, command));
                } catch (Exception e) {
                    RTE.LOGGER.warn("[WebMap] dispatch failed", e);
                    pending.future.complete(Outcome.failed("error"));
                }
            });
        } catch (Exception e) {
            RTE.LOGGER.warn("[WebMap] dispatch failed", e);
            pending.future.complete(Outcome.failed("error"));
        }
    }

    static Outcome execute(Simulator simulator, DispatchCommand command) {
        final long now = System.currentTimeMillis();
        return switch (command.action().scope) {
            case VEHICLE -> executeVehicle(simulator, command, now);
            case DEPOT -> executeDepot(simulator, command);
            case RAIL -> executeRail(simulator, command, now);
            case WORLD, SWITCH -> Outcome.failed("unsupported");
            case SIDING -> command.action() == DispatchCommand.Action.PLAN_TRIP ? TripPlanner.plan(simulator, command) : TripPlanner.launch(simulator, command, now);
            case ROUTE -> {
                if (!simulator.routeIdMap.containsKey(command.vehicleId())) {
                    yield Outcome.failed("route_not_found");
                }
                STATE.setRoutePriority(command.vehicleId(), (int) command.value());
                yield Outcome.ok();
            }
        };
    }

    private static Outcome executeVehicle(Simulator simulator, DispatchCommand command, long now) {
        final long id = command.vehicleId();
        Vehicle vehicle = null;
        Siding owner = null;
        for (final Siding siding : simulator.sidings) {
            for (final Vehicle candidate : SidingCompat.vehicles(siding)) {
                if (candidate.getId() == id) {
                    vehicle = candidate;
                    owner = siding;
                }
            }
        }
        if (vehicle == null) {
            STATE.forget(id);
            return Outcome.failed("vehicle_not_found");
        }
        final VehicleAccessor accessor = (VehicleAccessor) (Object) vehicle;
        switch (command.action()) {
            case HOLD -> STATE.hold(id, now, DispatchState.INDEFINITE);
            case RELEASE -> STATE.release(id);
            case DELAY -> STATE.hold(id, now, now + Math.round(command.value() * 1000));
            case SKIP -> {
                if (!vehicle.getIsOnRoute()) {
                    return Outcome.failed("not_on_route");
                }
                final int index = nextStop(vehicle.vehicleExtraData.immutablePath, accessor.getRailProgress());
                if (index < 0) {
                    return Outcome.failed("no_next_stop");
                }
                final List<PathData> path = vehicle.vehicleExtraData.immutablePath;
                if (index >= path.size() - 1 || path.get(index + 1).isOppositeRail(path.get(index))) {
                    return Outcome.failed("cannot_skip_terminus");
                }
                STATE.skip(id, index);
                if (accessor.getSpeed() > 0) {
                    ((VehicleDispatchAccessor) (Object) vehicle).rte$setNextStoppingIndex();
                }
            }
            case CANCEL_SKIP -> {
                STATE.cancelSkip(id);
                if (accessor.getSpeed() > 0) {
                    ((VehicleDispatchAccessor) (Object) vehicle).rte$setNextStoppingIndex();
                }
            }
            case SPEED_LIMIT -> STATE.setTrainLimit(id, command.value());
            case CLEAR_SPEED_LIMIT -> STATE.clearTrainLimit(id);
            case STOP -> STATE.stop(id, now);
            case RESUME -> STATE.resume(id);
            case RETURN_DEPOT -> {
                if (!SidingCompat.remove(owner, vehicle)) {
                    return Outcome.failed("remove_failed");
                }
                STATE.forget(id);
            }
            default -> {
                return Outcome.failed("unsupported");
            }
        }
        return Outcome.ok();
    }

    static int nextStop(List<PathData> path, double railProgress) {
        for (int i = 0; i < path.size(); i++) {
            final PathData pathData = path.get(i);
            if (pathData.getDwellTime() > 0 && pathData.getEndDistance() > railProgress + 1e-3) {
                return i;
            }
        }
        return -1;
    }

    private static Outcome executeDepot(Simulator simulator, DispatchCommand command) {
        final Depot depot = simulator.depotIdMap.get(command.vehicleId());
        if (depot == null) {
            return Outcome.failed("depot_not_found");
        }
        final ObjectArrayList<Depot> depots = new ObjectArrayList<>();
        depots.add(depot);
        switch (command.action()) {
            case DEPOT_GENERATE -> Depot.generateDepots(simulator, depots);
            case DEPOT_DEPLOY -> simulator.instantDeployDepots(depots);
            case DEPOT_CLEAR -> Depot.clearDepots(depots);
            default -> {
                return Outcome.failed("unsupported");
            }
        }
        return Outcome.ok();
    }

    private static Outcome executeRail(Simulator simulator, DispatchCommand command, long now) {
        final String rail = command.target();
        final boolean exists = simulator.railIdMap.containsKey(rail);
        switch (command.action()) {
            case SECTION_LIMIT -> {
                if (!exists) {
                    return Outcome.failed("rail_not_found");
                }
                STATE.setSectionLimit(rail, command.value());
            }
            case CLEAR_SECTION_LIMIT -> STATE.clearSectionLimit(rail);
            case BLOCK -> {
                if (!exists) {
                    return Outcome.failed("rail_not_found");
                }
                STATE.block(rail, now);
            }
            case UNBLOCK -> STATE.unblock(rail);
            default -> {
                return Outcome.failed("unsupported");
            }
        }
        return Outcome.ok();
    }

    public record Outcome(boolean success, String result, String data) {

        static Outcome ok() {
            return new Outcome(true, "ok", null);
        }

        static Outcome ok(String data) {
            return new Outcome(true, "ok", data);
        }

        static Outcome failed(String result) {
            return new Outcome(false, result, null);
        }

        static Outcome failed(String result, String data) {
            return new Outcome(false, result, data);
        }
    }

    private record Pending(DispatchCommand command, CompletableFuture<Outcome> future) {
    }
}
