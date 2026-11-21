package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.compat.SidingCompat;
import cn.jstxjf_.rte.mixin.SidingAccessor;
import cn.jstxjf_.rte.web.core.DispatchCommand;
import cn.jstxjf_.rte.web.core.DispatchState;
import cn.jstxjf_.rte.web.core.TrainSnapshot;
import org.mtr.core.data.Depot;
import org.mtr.core.data.PathData;
import org.mtr.core.data.Platform;
import org.mtr.core.data.Position;
import org.mtr.core.data.Siding;
import org.mtr.core.data.Station;
import org.mtr.core.data.Vehicle;
import org.mtr.core.data.VehicleExtraData;
import org.mtr.core.path.SidingPathFinder;
import org.mtr.core.simulation.Simulator;
import org.mtr.libraries.com.google.gson.JsonArray;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class TripPlanner {

    private static final long LEG_TIMEOUT_MS = 3000;
    private static final double PLATFORM_MARGIN = 3;

    private TripPlanner() {
    }

    public static DispatchService.Outcome plan(Simulator simulator, DispatchCommand command) {
        final Plan plan = build(simulator, command);
        if (plan.error != null) {
            return DispatchService.Outcome.failed(plan.error, plan.errorData());
        }
        final Set<String> rails = new LinkedHashSet<>();
        double length = 0;
        for (final PathData pathData : plan.visible()) {
            if (pathData.getRail() != null) {
                rails.add(pathData.getRail().getHexId());
            }
            length += pathData.getRailLength();
        }
        final JsonObject data = new JsonObject();
        final JsonArray railArray = new JsonArray();
        rails.forEach(railArray::add);
        data.add("rails", railArray);
        data.addProperty("length", Math.round(length));
        return DispatchService.Outcome.ok(data.toString());
    }

    public static DispatchService.Outcome launch(Simulator simulator, DispatchCommand command, long now) {
        final Plan plan = build(simulator, command);
        if (plan.error != null) {
            return DispatchService.Outcome.failed(plan.error, plan.errorData());
        }
        final Siding siding = plan.siding;
        final Depot depot = (Depot) siding.area;
        final ObjectArrayList<PathData> all = plan.all();
        SidingPathFinder.generatePathDataDistances(all, 0);
        PathData.writePathCache(all, simulator, siding.getTransportMode());
        final int firstSize = plan.toMain.size();
        final int mainSize = plan.main.size();
        final ObjectArrayList<PathData> toMain = new ObjectArrayList<>(all.subList(0, firstSize));
        final ObjectArrayList<PathData> main = new ObjectArrayList<>(all.subList(firstSize, firstSize + mainSize));
        final ObjectArrayList<PathData> toSiding = new ObjectArrayList<>(all.subList(firstSize + mainSize, all.size()));
        final double approachLength = toMain.get(toMain.size() - 1).getEndDistance();
        final double railLength = command.fromPlatform() ? 2 * approachLength - Siding.getTotalVehicleLength(siding.getVehicleCars()) : siding.getRailLength();
        final double finishDistance = command.fromPlatform() ? main.get(main.size() - 1).getEndDistance() + 0.5 : Double.NaN;
        final VehicleExtraData extraData = VehicleExtraData.create(depot.getId(), siding.getId(), railLength, siding.getVehicleCars(), toMain, main, toSiding,
            ((SidingAccessor) (Object) siding).rte$getDefaultPathData(), false, siding.getAcceleration(), siding.getDeceleration(), siding.getIsManual(),
            siding.getMaxManualSpeed(), siding.getManualToAutomaticTime());
        final Vehicle vehicle = new Vehicle(extraData, siding, siding.getTransportMode(), simulator);
        if (!command.fromPlatform()) {
            SidingCompat.vehicles(siding).removeIf(waiting -> !waiting.getIsOnRoute());
        }
        DispatchService.STATE.addCustomTrip(vehicle.getId(), new DispatchState.CustomTrip(command.label(), siding.getId(), command.stopIds(), now,
            command.fromPlatform(), finishDistance));
        SidingCompat.add(siding, vehicle);
        vehicle.startUp(-1, simulator.getCurrentMillis());
        final JsonObject data = new JsonObject();
        data.addProperty("vehicle", vehicle.getHexId());
        return DispatchService.Outcome.ok(data.toString());
    }

    private static Plan build(Simulator simulator, DispatchCommand command) {
        final Plan plan = new Plan(command.fromPlatform());
        final Siding siding = simulator.sidingIdMap.get(command.vehicleId());
        if (siding == null || !(siding.area instanceof Depot)) {
            return plan.fail("siding_not_found", -1);
        }
        if (siding.getVehicleCars().isEmpty() || ((SidingAccessor) (Object) siding).rte$getDefaultPathData() == null || siding.getTransportMode().continuousMovement) {
            return plan.fail("siding_unavailable", -1);
        }
        if (!command.fromPlatform() && SidingCompat.vehicles(siding).stream().anyMatch(Vehicle::getIsOnRoute)) {
            return plan.fail("siding_busy", -1);
        }
        final List<Platform> platforms = new ArrayList<>();
        for (final long id : command.stopIds()) {
            final Platform platform = simulator.platformIdMap.get(id);
            if (platform == null) {
                return plan.fail("platform_not_found", platforms.size());
            }
            if (platform.getTransportMode() != siding.getTransportMode()) {
                return plan.fail("mode_mismatch", platforms.size());
            }
            platforms.add(platform);
        }
        plan.siding = siding;
        final long altitude = ((Depot) siding.area).getCruisingAltitude();
        final int legOffset = command.fromPlatform() ? 1 : 0;
        if (command.fromPlatform()) {
            if (platformOccupied(command.dimension(), platforms.get(0))) {
                return plan.fail("platform_occupied", 0);
            }
            final ObjectArrayList<PathData> approach = findLeg(new SidingPathFinder<Depot, Siding, Station, Platform>(simulator, siding, platforms.get(0), -1), altitude);
            if (approach == null) {
                return plan.fail("path_not_found", 0);
            }
            final double trainLength = Siding.getTotalVehicleLength(siding.getVehicleCars());
            double length = 0;
            int start = approach.size();
            while (start > 1 && length < trainLength + 2) {
                start--;
                length += approach.get(start).getRailLength();
            }
            if (length < trainLength) {
                return plan.fail("train_too_long", 0);
            }
            plan.toMain.addAll(approach.subList(start, approach.size()));
        } else {
            final ObjectArrayList<PathData> first = findLeg(new SidingPathFinder<Depot, Siding, Station, Platform>(simulator, siding, platforms.get(0), -1), altitude);
            if (first == null) {
                return plan.fail("path_not_found", 0);
            }
            plan.toMain.addAll(first);
        }
        for (int i = 1; i < platforms.size(); i++) {
            final ObjectArrayList<PathData> leg = findLeg(new SidingPathFinder<Station, Platform, Station, Platform>(simulator, platforms.get(i - 1), platforms.get(i), -1), altitude);
            if (leg == null) {
                return plan.fail("path_not_found", i - legOffset + (command.fromPlatform() ? 1 : 0));
            }
            append(plan.main.isEmpty() ? plan.toMain : plan.main, plan.main, leg);
        }
        final ObjectArrayList<PathData> last = findLeg(new SidingPathFinder<Station, Platform, Depot, Siding>(simulator, platforms.get(platforms.size() - 1), siding, -1), altitude);
        if (last == null) {
            return plan.fail("path_not_found", platforms.size());
        }
        if (plan.main.isEmpty()) {
            plan.main.add(plan.toMain.remove(plan.toMain.size() - 1));
        }
        append(plan.main, plan.toSiding, last);
        if (plan.toSiding.isEmpty() || plan.toMain.isEmpty()) {
            return plan.fail("path_not_found", platforms.size());
        }
        return plan;
    }

    private static boolean platformOccupied(String dimension, Platform platform) {
        final Position position1 = ((cn.jstxjf_.rte.mixin.SavedRailBaseAccessor) (Object) platform).rte$getSavedPosition1();
        final Position position2 = ((cn.jstxjf_.rte.mixin.SavedRailBaseAccessor) (Object) platform).rte$getSavedPosition2();
        final double minX = Math.min(position1.getX(), position2.getX()) - PLATFORM_MARGIN;
        final double maxX = Math.max(position1.getX(), position2.getX()) + 1 + PLATFORM_MARGIN;
        final double minZ = Math.min(position1.getZ(), position2.getZ()) - PLATFORM_MARGIN;
        final double maxZ = Math.max(position1.getZ(), position2.getZ()) + 1 + PLATFORM_MARGIN;
        for (final TrainSnapshot.Train train : TrainSnapshotService.get(dimension).trains()) {
            for (final TrainSnapshot.Car car : train.cars()) {
                if (car.x() >= minX && car.x() <= maxX && car.z() >= minZ && car.z() <= maxZ) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void append(ObjectArrayList<PathData> previous, ObjectArrayList<PathData> target, ObjectArrayList<PathData> leg) {
        final ObjectArrayList<PathData> copy = new ObjectArrayList<>(leg);
        if (SidingPathFinder.overlappingPaths(previous, copy)) {
            copy.remove(0);
        }
        target.addAll(copy);
    }

    private static <T extends org.mtr.core.data.AreaBase<T, U>, U extends org.mtr.core.data.SavedRailBase<U, T>, V extends org.mtr.core.data.AreaBase<V, W>, W extends org.mtr.core.data.SavedRailBase<W, V>>
    ObjectArrayList<PathData> findLeg(SidingPathFinder<T, U, V, W> finder, long altitude) {
        final ObjectArrayList<SidingPathFinder<T, U, V, W>> finders = new ObjectArrayList<>();
        finders.add(finder);
        final ObjectArrayList<PathData> path = new ObjectArrayList<>();
        final boolean[] failed = {false};
        final long deadline = System.currentTimeMillis() + LEG_TIMEOUT_MS;
        while (!finders.isEmpty() && !failed[0] && System.currentTimeMillis() < deadline) {
            SidingPathFinder.findPathTick(path, finders, altitude, () -> {
            }, (start, end) -> failed[0] = true);
        }
        return failed[0] || !finders.isEmpty() || path.size() < 2 ? null : path;
    }

    private static final class Plan {

        private final boolean fromPlatform;
        private final ObjectArrayList<PathData> toMain = new ObjectArrayList<>();
        private final ObjectArrayList<PathData> main = new ObjectArrayList<>();
        private final ObjectArrayList<PathData> toSiding = new ObjectArrayList<>();
        private Siding siding;
        private String error;
        private int leg = -1;

        private Plan(boolean fromPlatform) {
            this.fromPlatform = fromPlatform;
        }

        private Plan fail(String error, int leg) {
            this.error = error;
            this.leg = leg;
            return this;
        }

        private String errorData() {
            final JsonObject data = new JsonObject();
            data.addProperty("leg", leg);
            data.addProperty("fromPlatform", fromPlatform);
            return data.toString();
        }

        private ObjectArrayList<PathData> all() {
            final ObjectArrayList<PathData> all = new ObjectArrayList<>(toMain);
            all.addAll(main);
            all.addAll(toSiding);
            return all;
        }

        private ObjectArrayList<PathData> visible() {
            if (!fromPlatform) {
                return all();
            }
            final ObjectArrayList<PathData> visible = new ObjectArrayList<>(toMain);
            visible.addAll(main);
            return visible;
        }
    }
}
