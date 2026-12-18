package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.compat.SidingCompat;
import cn.jstxjf_.rte.compat.VehicleCompat;
import cn.jstxjf_.rte.mixin.VehicleAccessor;
import cn.jstxjf_.rte.web.core.TrainSnapshot;
import net.minecraft.server.level.ServerLevel;
import org.mtr.core.data.Siding;
import org.mtr.core.data.Vehicle;
import org.mtr.core.data.VehicleCar;
import org.mtr.core.simulation.Simulator;
import org.mtr.core.tool.Vector;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectObjectImmutablePair;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public final class TrainSnapshotService {

    private static final int INTERVAL_TICKS = 10;
    private static final long RESUME_GAP_MS = 5_000;
    private static final double BLOCKS_PER_MILLISECOND_TO_KPH = 3600;
    private static final ConcurrentHashMap<String, TrainSnapshot> SNAPSHOTS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, cn.jstxjf_.rte.web.core.TrainHistory> HISTORIES = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, List<DepotStatus>> DEPOTS = new ConcurrentHashMap<>();

    public record DepotStatus(String id, String status, long generatedAt, List<SidingStatus> sidings) {
    }

    public record SidingStatus(String id, int vehicles, int onRoute, boolean available) {
    }

    public static List<DepotStatus> depots(String dimension) {
        return DEPOTS.getOrDefault(dimension, List.of());
    }

    private TrainSnapshotService() {
    }

    public static TrainSnapshot get(String dimension) {
        final TrainSnapshot snapshot = SNAPSHOTS.get(dimension);
        return snapshot == null ? TrainSnapshot.empty(dimension) : snapshot;
    }

    public static cn.jstxjf_.rte.web.core.TrainHistory history(String dimension) {
        return HISTORIES.computeIfAbsent(dimension, ignored -> new cn.jstxjf_.rte.web.core.TrainHistory());
    }

    public static java.util.Map<String, String> trainNames() {
        final java.util.Map<String, String> names = new java.util.HashMap<>();
        for (final TrainSnapshot snapshot : SNAPSHOTS.values()) {
            for (final TrainSnapshot.Train train : snapshot.trains()) {
                names.put(train.id(), train.routeName().isEmpty() ? train.id() : train.routeName() + " → " + train.destination());
            }
        }
        return names;
    }

    public static void clear() {
        SNAPSHOTS.clear();
        HISTORIES.clear();
        DEPOTS.clear();
    }

    private static final java.util.Set<String> CAPTURING = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static void tick(ServerLevel level) {
        if (!WebSnapshotService.isMounted() || !cn.jstxjf_.rte.RTEConfig.webMapEnabled || level.getGameTime() % INTERVAL_TICKS != 0
            || !WebSnapshotService.isActive() && !DispatchService.needsTrainSnapshots()) {
            return;
        }
        try {
            final Simulator simulator = cn.jstxjf_.rte.bridge.MtrBridge.simulator(level);
            if (simulator == null) {
                return;
            }
            final String dimension = WebSnapshotService.dimensionKey(level);
            if (!CAPTURING.add(dimension)) {
                return;
            }
            simulator.run(() -> {
                try {
                    capture(simulator, dimension);
                } finally {
                    CAPTURING.remove(dimension);
                }
            });
        } catch (Exception e) {
            RTE.LOGGER.debug("[WebMap] train snapshot failed", e);
        }
    }

    private static void capture(Simulator simulator, String dimension) {
        try {
            if (System.currentTimeMillis() - get(dimension).builtAtMillis() > RESUME_GAP_MS) {
                DispatchService.alerts(dimension).clear();
            }
            final TrainSnapshot snapshot = new TrainSnapshot(dimension, System.currentTimeMillis(), trains(simulator, dimension));
            SNAPSHOTS.put(dimension, snapshot);
            final List<DepotStatus> depots = new ArrayList<>();
            for (final org.mtr.core.data.Depot depot : simulator.depots) {
                final List<SidingStatus> sidings = new ArrayList<>();
                for (final Siding siding : simulator.sidings) {
                    if (siding.area != depot) {
                        continue;
                    }
                    int total = 0;
                    int onRoute = 0;
                    for (final Vehicle vehicle : SidingCompat.vehicles(siding)) {
                        total++;
                        if (vehicle.getIsOnRoute()) {
                            onRoute++;
                        }
                    }
                    sidings.add(new SidingStatus(siding.getHexId(), total, onRoute, !siding.getVehicleCars().isEmpty()));
                }
                depots.add(new DepotStatus(depot.getHexId(), String.valueOf(depot.getLastGeneratedStatus()), depot.getLastGeneratedMillis(), List.copyOf(sidings)));
            }
            DEPOTS.put(dimension, List.copyOf(depots));
            history(dimension).record(snapshot);
        } catch (Exception e) {
            RTE.LOGGER.debug("[WebMap] train snapshot failed", e);
        }
    }

    private static List<TrainSnapshot.Train> trains(Simulator simulator, String dimension) {
        final List<TrainSnapshot.Train> trains = new ArrayList<>();
        final java.util.Set<Long> alive = new java.util.HashSet<>();
        final List<cn.jstxjf_.rte.web.core.AlertTracker.Observation> observations = new ArrayList<>();
        final long now = System.currentTimeMillis();
        for (final Siding siding : simulator.sidings) {
            for (final Vehicle vehicle : new ArrayList<>(SidingCompat.vehicles(siding))) {
                alive.add(vehicle.getId());
                clearPassedSkip(vehicle);
                final TrainSnapshot.Train train = train(simulator, vehicle, now);
                if (train != null) {
                    trains.add(train);
                    observations.add(new cn.jstxjf_.rte.web.core.AlertTracker.Observation(train.id(), train.speedKph(), train.dwelling(),
                        !vehicle.getIsOnRoute() || (train.flags() & (cn.jstxjf_.rte.web.core.DispatchState.FLAG_HELD | cn.jstxjf_.rte.web.core.DispatchState.FLAG_STOPPED)) != 0));
                }
            }
        }
        DispatchService.observeVehicles(dimension, alive);
        refreshInterlock(simulator, now);
        planYields(simulator, now);
        DispatchService.alerts(dimension).observe(observations, now);
        return List.copyOf(trains);
    }

    private static final double INTERLOCK_AHEAD = 300;

    private static void refreshInterlock(Simulator simulator, long now) {
        if (!cn.jstxjf_.rte.RTEConfig.crossingInterlock || DispatchService.INTERLOCK.crossingCount() == 0) {
            return;
        }
        final java.util.Map<Long, cn.jstxjf_.rte.web.core.CrossingInterlock.Presence> presences = new java.util.HashMap<>();
        for (final Siding siding : simulator.sidings) {
            for (final Vehicle vehicle : new ArrayList<>(SidingCompat.vehicles(siding))) {
                presences.put(vehicle.getId(), presence(vehicle));
            }
        }
        DispatchService.INTERLOCK.refresh(presences, now);
    }

    private static cn.jstxjf_.rte.web.core.CrossingInterlock.Presence presence(Vehicle vehicle) {
        final java.util.Set<String> occupied = new java.util.HashSet<>();
        final java.util.Set<String> ahead = new java.util.HashSet<>();
        final VehicleAccessor accessor = (VehicleAccessor) (Object) vehicle;
        final double progress = accessor.getRailProgress();
        final double length = vehicle.vehicleExtraData.getTotalVehicleLength();
        for (final org.mtr.core.data.PathData pathData : vehicle.vehicleExtraData.immutablePath) {
            final org.mtr.core.data.Rail rail = pathData.getRail();
            if (rail == null || pathData.getEndDistance() < progress - length || pathData.getStartDistance() > progress + INTERLOCK_AHEAD) {
                continue;
            }
            if (pathData.getStartDistance() <= progress) {
                occupied.add(rail.getHexId());
            } else {
                ahead.add(rail.getHexId());
            }
        }
        return new cn.jstxjf_.rte.web.core.CrossingInterlock.Presence(occupied, ahead, accessor.getSpeed() > 0);
    }

    private static void planYields(Simulator simulator, long now) {
        final List<Long> scope = new ArrayList<>();
        for (final Siding siding : simulator.sidings) {
            for (final Vehicle vehicle : new ArrayList<>(SidingCompat.vehicles(siding))) {
                scope.add(vehicle.getId());
            }
        }
        if (!DispatchService.STATE.hasRoutePriorities()) {
            DispatchService.STATE.updateYielding(scope, java.util.Map.of(), now);
            return;
        }
        final java.util.IdentityHashMap<org.mtr.core.data.Rail, String> railIds = new java.util.IdentityHashMap<>();
        final List<cn.jstxjf_.rte.web.core.YieldRules.TrainPath> paths = new ArrayList<>();
        for (final Siding siding : simulator.sidings) {
            for (final Vehicle vehicle : new ArrayList<>(SidingCompat.vehicles(siding))) {
                if (vehicle.getIsOnRoute()) {
                    paths.add(trainPath(vehicle, railIds));
                }
            }
        }
        final List<Long> atPlatform = new ArrayList<>();
        for (final cn.jstxjf_.rte.web.core.YieldRules.TrainPath path : paths) {
            if (path.stoppedAtPlatform()) {
                atPlatform.add(path.id());
            }
        }
        final java.util.Map<Long, Long> decided = new java.util.HashMap<>();
        for (final java.util.Map.Entry<Long, cn.jstxjf_.rte.web.core.YieldRules.Decision> entry : cn.jstxjf_.rte.web.core.YieldRules.decide(paths).entrySet()) {
            decided.put(entry.getKey(), entry.getValue().forTrain());
        }
        DispatchService.STATE.updateYielding(scope, decided, atPlatform, now);
    }

    private static cn.jstxjf_.rte.web.core.YieldRules.TrainPath trainPath(Vehicle vehicle, java.util.IdentityHashMap<org.mtr.core.data.Rail, String> railIds) {
        final VehicleAccessor accessor = (VehicleAccessor) (Object) vehicle;
        final double progress = accessor.getRailProgress();
        final List<org.mtr.core.data.PathData> path = vehicle.vehicleExtraData.immutablePath;
        final int priority = DispatchService.STATE.isCustomTrip(vehicle.getId()) ? 0 : DispatchService.STATE.routePriority(vehicle.vehicleExtraData.getThisRouteId());
        int index = 0;
        while (index < path.size() && path.get(index).getEndDistance() <= progress + 1e-6) {
            index++;
        }
        String platformRail = null;
        boolean atPlatform = false;
        if (accessor.getSpeed() <= 0 && index > 0 && index < path.size()) {
            final org.mtr.core.data.PathData previous = path.get(index - 1);
            if (previous.getDwellTime() > 1 && Math.abs(path.get(index).getStartDistance() - progress) < 1e-6) {
                atPlatform = true;
                platformRail = railId(previous, railIds);
            }
        }
        final List<String> departure = new ArrayList<>();
        final java.util.Map<String, Double> upcoming = new java.util.LinkedHashMap<>();
        for (int i = index; i < path.size(); i++) {
            final org.mtr.core.data.PathData pathData = path.get(i);
            final double distance = Math.max(0, pathData.getStartDistance() - progress);
            if (distance > cn.jstxjf_.rte.web.core.YieldRules.HORIZON) {
                break;
            }
            final String rail = railId(pathData, railIds);
            if (rail == null) {
                continue;
            }
            upcoming.putIfAbsent(rail, distance);
            if (atPlatform && distance <= cn.jstxjf_.rte.web.core.YieldRules.DEPARTURE_WINDOW) {
                departure.add(rail);
            }
        }
        final List<String> behind = new ArrayList<>();
        final List<String> occupied = new ArrayList<>();
        final double length = vehicle.vehicleExtraData.getTotalVehicleLength();
        for (int i = Math.min(index, path.size()) - 1; i >= 0; i--) {
            final org.mtr.core.data.PathData pathData = path.get(i);
            final double gap = progress - pathData.getEndDistance();
            if (gap > cn.jstxjf_.rte.web.core.YieldRules.BEHIND_WINDOW) {
                break;
            }
            final String rail = railId(pathData, railIds);
            if (rail != null) {
                behind.add(rail);
                if (gap < length) {
                    occupied.add(rail);
                }
            }
        }
        return new cn.jstxjf_.rte.web.core.YieldRules.TrainPath(vehicle.getId(), priority, atPlatform, platformRail, departure, upcoming, behind, occupied, index < path.size() ? progress - path.get(index).getStartDistance() : 0, accessor.getSpeed());
    }

    private static String railId(org.mtr.core.data.PathData pathData, java.util.IdentityHashMap<org.mtr.core.data.Rail, String> railIds) {
        final org.mtr.core.data.Rail rail = pathData.getRail();
        return rail == null ? null : railIds.computeIfAbsent(rail, org.mtr.core.data.Rail::getHexId);
    }

    private static void clearPassedSkip(Vehicle vehicle) {
        final int skip = DispatchService.STATE.skipIndex(vehicle.getId());
        if (skip < 0) {
            return;
        }
        final List<org.mtr.core.data.PathData> path = vehicle.vehicleExtraData.immutablePath;
        if (skip >= path.size() || ((VehicleAccessor) (Object) vehicle).getRailProgress() > path.get(skip).getEndDistance() + 1) {
            DispatchService.STATE.cancelSkip(vehicle.getId());
        }
    }

    private static TrainSnapshot.Train train(Simulator simulator, Vehicle vehicle, long now) {
        final List<TrainSnapshot.Car> cars = new ArrayList<>();
        try {
            for (final ObjectObjectImmutablePair<VehicleCar, ObjectArrayList<ObjectObjectImmutablePair<Vector, Vector>>> car : VehicleCompat.carsAndBogies(vehicle)) {
                final ObjectArrayList<ObjectObjectImmutablePair<Vector, Vector>> bogies = car.right();
                final double[] points = new double[bogies.size() * 6];
                int index = 0;
                for (final ObjectObjectImmutablePair<Vector, Vector> bogie : bogies) {
                    points[index++] = bogie.left().x();
                    points[index++] = bogie.left().y();
                    points[index++] = bogie.left().z();
                    points[index++] = bogie.right().x();
                    points[index++] = bogie.right().y();
                    points[index++] = bogie.right().z();
                }
                cars.add(TrainSnapshot.carFromBogies(car.left().getVehicleId(), car.left().getLength(), car.left().getWidth(), points));
            }
        } catch (Exception e) {
            return null;
        }
        if (cars.isEmpty()) {
            return null;
        }
        final VehicleAccessor accessor = (VehicleAccessor) (Object) vehicle;
        final double speedKph = accessor.getSpeed() * BLOCKS_PER_MILLISECOND_TO_KPH;
        final boolean dwelling = accessor.getSpeed() == 0 && accessor.rte$getElapsedDwellTime() > 0;
        final cn.jstxjf_.rte.web.core.DispatchState.CustomTrip trip = DispatchService.STATE.customTrip(vehicle.getId());
        final String depotId = org.mtr.core.tool.Utilities.numberToPaddedHexString(vehicle.vehicleExtraData.getDepotId());
        final int flags = DispatchService.STATE.flags(vehicle.getId(), now) | (vehicle.getIsOnRoute() ? 0 : cn.jstxjf_.rte.web.core.DispatchState.FLAG_DEPOT);
        final double limit = DispatchService.STATE.trainLimitKph(vehicle.getId());
        if (trip != null) {
            final org.mtr.core.data.Depot depot = simulator.depotIdMap.get(vehicle.vehicleExtraData.getDepotId());
            return new TrainSnapshot.Train(vehicle.getHexId(), "", depot == null ? 0 : depot.getColor(), trip.label(),
                stationName(simulator, trip.stops().get(trip.stops().size() - 1)), nextStop(simulator, vehicle), vehicle.getTransportMode().toString(),
                speedKph, dwelling, List.copyOf(cars), depotId, flags, limit);
        }
        final org.mtr.core.data.Route route = simulator.routeIdMap.get(vehicle.vehicleExtraData.getThisRouteId());
        return new TrainSnapshot.Train(vehicle.getHexId(), route == null ? "" : route.getHexId(),
            vehicle.vehicleExtraData.getThisRouteColor(), nullToEmpty(vehicle.vehicleExtraData.getThisRouteName()),
            nullToEmpty(vehicle.vehicleExtraData.getThisRouteDestination()), nullToEmpty(vehicle.vehicleExtraData.getNextStationName()),
            vehicle.getTransportMode().toString(), speedKph, dwelling, List.copyOf(cars), depotId, flags, limit);
    }

    private static String stationName(Simulator simulator, long platformId) {
        final org.mtr.core.data.Platform platform = simulator.platformIdMap.get(platformId);
        return platform == null || platform.area == null ? "" : platform.area.getName();
    }

    private static String nextStop(Simulator simulator, Vehicle vehicle) {
        final double progress = ((VehicleAccessor) (Object) vehicle).getRailProgress();
        for (final org.mtr.core.data.PathData pathData : vehicle.vehicleExtraData.immutablePath) {
            if (pathData.getDwellTime() > 1 && pathData.getEndDistance() > progress + 1e-3) {
                return stationName(simulator, pathData.getSavedRailBaseId());
            }
        }
        return "";
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
