package cn.jstxjf_.rte.dev;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.compat.RailFactory;
import org.mtr.core.data.Depot;
import org.mtr.core.data.Platform;
import org.mtr.core.data.Position;
import org.mtr.core.data.Rail;
import org.mtr.core.data.Route;
import org.mtr.core.data.RoutePlatformData;
import org.mtr.core.data.Siding;
import org.mtr.core.data.Station;
import org.mtr.core.data.TransportMode;
import org.mtr.core.data.VehicleCar;
import org.mtr.core.operation.UpdateDataRequest;
import org.mtr.core.simulation.Simulator;
import org.mtr.core.tool.Angle;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TestNetwork {

    private static final long Y = -60;
    private static final long X0 = -500;
    private static final long X1 = 3100;
    private static final long Z0 = 700;
    private static final long Z1 = 1900;
    private static final long R = 100;
    private static final long GAP = 6;
    private static final long PLATFORM_HALF = 60;
    private static final long LOOP_HALF = 160;
    private static final long LOOP_OFFSET = 7;
    static final long MAIN_SPEED = 120;
    static final long CURVE_SPEED = 80;
    static final long TURNOUT_SPEED = 50;
    private static final long PLATFORM_DWELL = 15000;
    private static final long TERMINUS = 600;
    private static final java.util.Set<Long> ELEVATED = java.util.Set.of(-48L, -36L, -24L);

    final List<RailSpec> rails = new ArrayList<>();
    final Map<String, StopSpec> stops = new LinkedHashMap<>();
    final List<SidingSpec> sidings = new ArrayList<>();
    final List<RouteSpec> routes = new ArrayList<>();
    final Map<String, DepotSpec> depotSpecs = new LinkedHashMap<>();

    private TestNetwork() {
    }

    public static String build(Simulator simulator) {
        final TestNetwork network = new TestNetwork();
        network.layout();
        final String cleared = clear(simulator, network);
        return cleared + "; " + network.create(simulator);
    }

    private static String clear(Simulator simulator, TestNetwork network) {
        final java.util.Set<String> stationNames = new java.util.HashSet<>();
        network.stops.values().forEach(stop -> stationNames.add(stop.name));
        final org.mtr.core.operation.DeleteDataRequest request = new org.mtr.core.operation.DeleteDataRequest();
        int count = 0;
        for (final Station station : simulator.stations) {
            if (stationNames.contains(station.getName()) || retiredGridName(station.getName())) {
                request.addStationId(station.getId());
                count++;
            }
        }
        final java.util.Set<String> routeNames = new java.util.HashSet<>(ROUTE_NAMES);
        for (final RouteSpec spec : network.routes) {
            routeNames.add(spec.name());
        }
        for (final Route route : simulator.routes) {
            if (routeNames.contains(route.getName()) || retiredGridName(route.getName())) {
                request.addRouteId(route.getId());
                count++;
            }
        }
        for (final Depot depot : simulator.depots) {
            if (depot.getName().startsWith("测试")) {
                request.addDepotId(depot.getId());
                count++;
            }
        }
        for (final Rail rail : simulator.rails) {
            final String id = rail.getHexId();
            if (inArea(rail, simulator)) {
                request.addRailId(id);
                count++;
            }
        }
        request.delete(simulator);
        return "cleared " + count;
    }

    private static boolean inArea(Rail rail, Simulator simulator) {
        for (final Position position : new Position[]{((cn.jstxjf_.rte.data.RailExtraSupplier) (Object) rail).getExtraPosition1(), ((cn.jstxjf_.rte.data.RailExtraSupplier) (Object) rail).getExtraPosition2()}) {
            if (position == null || !inGround(position) && !inElevated(position) && !MetroBuilder.contains(position) && !inRetiredGrid(position)) {
                return false;
            }
        }
        return true;
    }

    private static boolean inGround(Position position) {
        return position.getY() == Y && position.getX() >= X0 - 60 && position.getX() <= X1 + 1500 && position.getZ() >= Z0 - 60 && position.getZ() <= Z1 + 60;
    }

    private static boolean inRetiredGrid(Position position) {
        return (position.getY() == -40 || position.getY() == -20) && position.getX() >= 4100 && position.getX() <= 17900 && position.getZ() >= -6900 && position.getZ() <= 6900;
    }

    private static boolean retiredGridName(String name) {
        return name.matches("^[纵横]\\d.*") || name.contains("枢纽|Hub V");
    }

    private static boolean inElevated(Position position) {
        return ELEVATED.contains(position.getY()) && position.getX() >= -1800 && position.getX() <= 4000 && position.getZ() >= -1400 && position.getZ() <= 3000;
    }

    private static final java.util.Set<String> ROUTE_NAMES = java.util.Set.of("外环普通|Outer Local", "外环快车|Outer Express", "内环普通|Inner Local", "内环快车|Inner Express", "支线|Branch");

    public static String deploy(Simulator simulator) {
        final ObjectArrayList<Depot> depots = new ObjectArrayList<>();
        for (final Depot depot : simulator.depots) {
            if (depot.getName().startsWith("测试")) {
                depots.add(depot);
            }
        }
        simulator.instantDeployDepots(depots);
        return "deployed " + depots.size() + " depots";
    }

    private void layout() {
        final Side outerTop = new Side(X0 + R, Z0, 1, 0, 0, -1, "o");
        outerTop.siding("测试外环普通车厂|Outer Local Depot", X0 + 130, X0 + 230, X0 + 400, X0 + 520, 2, 0);
        outerTop.siding("测试外环快车车厂|Outer Express Depot", X0 + 130, X0 + 230, X0 + 400, X0 + 520, 2, 2);
        outerTop.station("北一|North 1", X0 + 700, false, "N1");
        outerTop.station("北二|North 2", X0 + 1500, true, "N2");
        outerTop.node(X0 + 2150);
        outerTop.station("北三|North 3", X0 + 2300, false, "N3");
        outerTop.station("北四|North 4", X0 + 2900, false, "N4");
        outerTop.end(X1 - R);

        final Side innerTop = new Side(X1 - R, Z0 + GAP, -1, 0, 0, 1, "i");
        innerTop.siding("测试内环普通车厂|Inner Local Depot", X1 - 120, X1 - 220, X1 - 390, X1 - 480, 2, 0);
        innerTop.siding("测试内环快车车厂|Inner Express Depot", X1 - 120, X1 - 220, X1 - 390, X1 - 480, 2, 2);
        innerTop.station("北四|North 4", X0 + 2900, false, "N4");
        innerTop.station("北三|North 3", X0 + 2300, false, "N3");
        innerTop.node(X0 + 2200);
        innerTop.station("北二|North 2", X0 + 1500, true, "N2");
        innerTop.station("北一|North 1", X0 + 700, false, "N1");
        innerTop.end(X0 + R);

        final Side outerBottom = new Side(X1 - R, Z1, -1, 0, 0, 1, "o");
        outerBottom.station("南一|South 1", X0 + 2900, false, "S1");
        outerBottom.station("南二|South 2", X0 + 2100, true, "S2");
        outerBottom.station("南三|South 3", X0 + 1300, false, "S3");
        outerBottom.station("南四|South 4", X0 + 600, false, "S4");
        outerBottom.end(X0 + R);

        final Side innerBottom = new Side(X0 + R, Z1 - GAP, 1, 0, 0, -1, "i");
        innerBottom.station("南四|South 4", X0 + 600, false, "S4");
        innerBottom.station("南三|South 3", X0 + 1300, false, "S3");
        innerBottom.station("南二|South 2", X0 + 2100, true, "S2");
        innerBottom.station("南一|South 1", X0 + 2900, false, "S1");
        innerBottom.end(X1 - R);

        final long junction = Z0 + 400;
        final Side outerRight = new Side(X1, Z0 + R, 0, 1, 1, 0, "o");
        outerRight.node(junction);
        outerRight.end(Z1 - R);
        final Side innerRight = new Side(X1 - GAP, Z1 - R, 0, -1, -1, 0, "i");
        innerRight.node(junction + GAP);
        innerRight.end(Z0 + R);
        final Side outerLeft = new Side(X0, Z1 - R, 0, -1, -1, 0, "o");
        outerLeft.end(Z0 + R);
        final Side innerLeft = new Side(X0 + GAP, Z0 + R, 0, 1, 1, 0, "i");
        innerLeft.end(Z1 - R);

        curve(X1 - R, Z0, Angle.E, X1, Z0 + R, Angle.S);
        curve(X1, Z1 - R, Angle.S, X1 - R, Z1, Angle.W);
        curve(X0 + R, Z1, Angle.W, X0, Z1 - R, Angle.N);
        curve(X0, Z0 + R, Angle.N, X0 + R, Z0, Angle.E);
        final long innerRadius = R - GAP;
        curve(X1 - GAP, Z0 + R, Angle.N, X1 - R, Z0 + GAP, Angle.W);
        curve(X0 + R, Z0 + GAP, Angle.W, X0 + GAP, Z0 + R, Angle.S);
        curve(X0 + GAP, Z1 - R, Angle.S, X0 + R, Z1 - GAP, Angle.E);
        curve(X1 - R, Z1 - GAP, Angle.E, X1 - GAP, Z1 - R, Angle.N);
        if (innerRadius <= 0) {
            throw new IllegalStateException();
        }

        final long branchA = junction + R;
        final long branchB = branchA + GAP;
        curve(X1, junction, Angle.S, X1 + R, branchA, Angle.E);
        straight(X1 + R, branchA, X1 + 640, branchA, MAIN_SPEED, 0);
        platform("东一|East 1", "E1A", X1 + 640, branchA, X1 + 760, branchA);
        straight(X1 + 760, branchA, X1 + 1150, branchA, MAIN_SPEED, 0);
        straight(X1 + 1150, branchA, X1 + 1300, branchA, CURVE_SPEED, CURVE_SPEED);
        platform("东二|East 2", "E2", X1 + 1300, branchA, X1 + 1420, branchA);
        rails.add(new RailSpec(new Position(X1 + 1150, Y, branchA), Angle.W, new Position(X1 + 1050, Y, branchB), Angle.E, TURNOUT_SPEED, 0, Kind.TRACK));
        straight(X1 + 1050, branchB, X1 + 760, branchB, MAIN_SPEED, 0);
        platform("东一|East 1", "E1B", X1 + 760, branchB, X1 + 640, branchB);
        straight(X1 + 640, branchB, X1 + R - GAP, branchB, MAIN_SPEED, 0);
        rails.add(new RailSpec(new Position(X1 + R - GAP, Y, branchB), Angle.W, new Position(X1 - GAP, Y, branchB - R), Angle.S, CURVE_SPEED, 0, Kind.TRACK));
        if (branchB - R != junction + GAP) {
            throw new IllegalStateException("branch geometry");
        }

        final Corridor cross = new Corridor("X", false, 800, -1100, 2700, -48);
        cross.depots("测试十字线普通车厂|Cross Local Depot", "测试十字线快车车厂|Cross Express Depot");
        cross.station("北站|North Station", 300, false, "NS");
        cross.station("北二|North 2", 700, false, "N2");
        cross.station("中央|Central", 1300, false, "C");
        cross.station("南湖|South Lake", 1620, true, "SL");
        cross.station("南三|South 3", 1900, false, "S3");
        cross.finish("北港|North Port", "南港|South Port");
        cross.routes("十字线普通|Cross Local", 0x00897B, "十字线快车|Cross Express", 0xAD1457, "C");

        final Corridor eastWest = new Corridor("W", true, 1300, -1500, 3700, -36);
        eastWest.depots("测试东西线普通车厂|East-West Local Depot", "测试东西线快车车厂|East-West Express Depot");
        eastWest.station("西湖|West Lake", 0, false, "WL");
        eastWest.station("中央|Central", 800, false, "C");
        eastWest.station("东湖|East Lake", 2000, true, "EL");
        eastWest.station("东园|East Garden", 2800, false, "EG");
        eastWest.finish("西港|West Port", "东港|East Port");
        eastWest.routes("东西线普通|East-West Local", 0x7CB342, "东西线快车|East-West Express", 0xF9A825, "C");

        final Corridor north = new Corridor("B", true, 300, -700, 2900, -24);
        north.depots("测试北环线普通车厂|North Line Local Depot", "测试北环线快车车厂|North Line Express Depot");
        north.station("北站|North Station", 800, false, "NS");
        north.station("北湖|North Lake", 1500, false, "NL");
        north.station("东北|Northeast", 2100, true, "NE");
        north.finish("西北|Northwest", "远东|Far East");
        north.routes("北环线普通|North Line Local", 0x5E35B1, "北环线快车|North Line Express", 0x8D6E63, "NS");

        new MetroBuilder(this).build();

        final long branchDepotX = X0 + 1900;
        sidings.add(new SidingSpec("测试支线车厂|Branch Depot", branchDepotX, Z0 - 14, branchDepotX + 150, Z0 - 14, Y));
        rails.add(new RailSpec(new Position(branchDepotX + 150, Y, Z0 - 14), Angle.E, new Position(branchDepotX + 250, Y, Z0), Angle.W, TURNOUT_SPEED, 0, Kind.TRACK));
        rails.add(new RailSpec(new Position(branchDepotX + 300, Y, Z0 + GAP), Angle.W, new Position(branchDepotX + 150, Y, Z0 - 14), Angle.E, TURNOUT_SPEED, 0, Kind.TRACK));
    }

    private void curve(long x1, long z1, Angle a1, long x2, long z2, Angle a2) {
        rails.add(new RailSpec(new Position(x1, Y, z1), a1, new Position(x2, Y, z2), a2.getOpposite(), CURVE_SPEED, 0, Kind.TRACK));
    }

    private void straight(long x1, long z1, long x2, long z2, long forward, long backward) {
        final Angle angle = angleOf(x2 - x1, z2 - z1);
        rails.add(new RailSpec(new Position(x1, Y, z1), angle, new Position(x2, Y, z2), angle.getOpposite(), forward, backward, Kind.TRACK));
    }

    private void platform(String station, String key, long x1, long z1, long x2, long z2) {
        final Angle angle = angleOf(x2 - x1, z2 - z1);
        final Position p1 = new Position(x1, Y, z1);
        final Position p2 = new Position(x2, Y, z2);
        rails.add(new RailSpec(p1, angle, p2, angle.getOpposite(), 0, 0, Kind.PLATFORM));
        stops.computeIfAbsent(key, ignored -> new StopSpec(station)).platforms.add(new Position[]{p1, p2});
    }

    private static Angle angleOf(long dx, long dz) {
        if (dx > 0) {
            return Angle.E;
        }
        if (dx < 0) {
            return Angle.W;
        }
        return dz > 0 ? Angle.S : Angle.N;
    }

    private final class Corridor {

        private final String code;
        private final long start;
        private final long end;
        private final long d;
        private final Side forward;
        private final Side backward;
        private final List<String[]> stations = new ArrayList<>();
        private final List<String> depotNames = new ArrayList<>();

        private Corridor(String code, boolean alongX, long fixed, long start, long end, long y) {
            this.code = code;
            this.start = start;
            this.end = end;
            d = Long.signum(end - start);
            final long forwardStart = start + d * TERMINUS;
            final long backwardStart = end - d * TERMINUS;
            forward = alongX ? new Side(forwardStart, fixed, d, 0, 0, -1, "a", y) : new Side(fixed, forwardStart, 0, d, -1, 0, "a", y);
            backward = alongX ? new Side(backwardStart, fixed + GAP, -d, 0, 0, 1, "b", y) : new Side(fixed + GAP, backwardStart, 0, -d, 1, 0, "b", y);
        }

        private void depots(String local, String express) {
            final long base = start + d * TERMINUS;
            forward.siding(local, base + d * 30, base + d * 130, base + d * 300, base + d * 420, 2, 0);
            forward.siding(express, base + d * 30, base + d * 130, base + d * 300, base + d * 420, 2, 2);
            depotNames.add(local);
            depotNames.add(express);
        }

        private void station(String name, long center, boolean passing, String key) {
            stations.add(new String[]{name, String.valueOf(center), String.valueOf(passing), code + key});
            forward.station(name, center, passing, code + key);
        }

        private void finish(String startTerminus, String endTerminus) {
            terminus(forward, endTerminus, end, code + "T2");
            for (int i = stations.size() - 1; i >= 0; i--) {
                final String[] station = stations.get(i);
                backward.station(station[0], Long.parseLong(station[1]), Boolean.parseBoolean(station[2]), station[3]);
            }
            terminus(backward, startTerminus, start, code + "T1");
        }

        private void terminus(Side side, String name, long tip, String key) {
            final long direction = side.direction();
            final long loopStart = tip - direction * R;
            final long platformStart = loopStart - direction * 120;
            final Angle ahead = side.forward();
            final Angle back = ahead.getOpposite();
            final Angle across = angleOf(-side.nx, -side.nz);
            side.advanceTo(platformStart);
            final Position p1 = side.at(platformStart, 0);
            final Position p2 = side.at(loopStart, 0);
            rails.add(new RailSpec(p1, ahead, p2, back, 0, 0, Kind.PLATFORM));
            stops.computeIfAbsent(key, ignored -> new StopSpec(name)).platforms.add(new Position[]{p1, p2});
            final Position apex = side.at(tip, -R);
            final Position turned = side.at(loopStart, -2 * R);
            final Position straightEnd = side.at(loopStart - direction * 100, -2 * R);
            rails.add(new RailSpec(p2, ahead, apex, across.getOpposite(), CURVE_SPEED, 0, Kind.TRACK));
            rails.add(new RailSpec(apex, across, turned, ahead, CURVE_SPEED, 0, Kind.TRACK));
            rails.add(new RailSpec(turned, back, straightEnd, ahead, CURVE_SPEED, 0, Kind.TRACK));
            rails.add(new RailSpec(straightEnd, back, side.at(tip - direction * TERMINUS, -GAP), ahead, CURVE_SPEED, 0, Kind.TRACK));
        }

        private void routes(String localName, int localColor, String expressName, int expressColor, String... expressStops) {
            final List<String> local = new ArrayList<>();
            for (final String[] station : stations) {
                local.add(station[3] + "a");
            }
            local.add(code + "T2");
            for (int i = stations.size() - 1; i >= 0; i--) {
                local.add(stations.get(i)[3] + "b");
            }
            local.add(code + "T1");
            final java.util.Set<String> keep = new java.util.HashSet<>();
            for (final String stop : expressStops) {
                keep.add(code + stop + "a");
                keep.add(code + stop + "b");
            }
            keep.add(code + "T1");
            keep.add(code + "T2");
            final List<String> express = new ArrayList<>();
            for (final String key : local) {
                if (keep.contains(key)) {
                    express.add(key);
                }
            }
            local.add(local.get(0));
            express.add(express.get(0));
            routes.add(new RouteSpec(localName, localColor, 0, local));
            routes.add(new RouteSpec(expressName, expressColor, 1, express));
            depotSpecs.put(depotNames.get(0), new DepotSpec(localName, true, 2));
            depotSpecs.put(depotNames.get(1), new DepotSpec(expressName, true, 2));
        }
    }

    private final class Side {

        private final long ux;
        private final long uz;
        private final long nx;
        private final long nz;
        private final long fixed;
        private long cursor;
        private final boolean alongX;
        private final List<long[]> pendingSidings = new ArrayList<>();
        private final String suffix;
        private final long y;

        private Side(long startX, long startZ, long ux, long uz, long nx, long nz, String suffix) {
            this(startX, startZ, ux, uz, nx, nz, suffix, Y);
        }

        private Side(long startX, long startZ, long ux, long uz, long nx, long nz, String suffix, long y) {
            this.y = y;
            this.suffix = suffix;
            this.ux = ux;
            this.uz = uz;
            this.nx = nx;
            this.nz = nz;
            alongX = ux != 0;
            fixed = alongX ? startZ : startX;
            cursor = alongX ? startX : startZ;
        }

        private long direction() {
            return alongX ? ux : uz;
        }

        private Position at(long along, long offset) {
            return alongX ? new Position(along, y, fixed + offset * nz) : new Position(fixed + offset * nx, y, along);
        }

        private Angle forward() {
            return angleOf(ux, uz);
        }

        private void advanceTo(long along) {
            if (along == cursor) {
                return;
            }
            if ((along - cursor) * direction() < 0) {
                throw new IllegalStateException("side goes backwards " + cursor + " -> " + along);
            }
            rails.add(new RailSpec(at(cursor, 0), forward(), at(along, 0), forward().getOpposite(), MAIN_SPEED, 0, Kind.TRACK));
            cursor = along;
        }

        private void node(long along) {
            advanceTo(along);
        }

        private void end(long along) {
            advanceTo(along);
        }

        private void station(String name, long center, boolean passing, String key) {
            final long d = direction();
            if (!passing) {
                advanceTo(center - d * PLATFORM_HALF);
                final Position p1 = at(cursor, 0);
                final Position p2 = at(center + d * PLATFORM_HALF, 0);
                rails.add(new RailSpec(p1, forward(), p2, forward().getOpposite(), 0, 0, Kind.PLATFORM));
                stops.computeIfAbsent(key + suffix, ignored -> new StopSpec(name)).platforms.add(new Position[]{p1, p2});
                cursor = center + d * PLATFORM_HALF;
                return;
            }
            final long split = center - d * LOOP_HALF;
            final long merge = center + d * LOOP_HALF;
            advanceTo(split);
            final Position loopStart = at(center - d * PLATFORM_HALF, LOOP_OFFSET);
            final Position loopEnd = at(center + d * PLATFORM_HALF, LOOP_OFFSET);
            rails.add(new RailSpec(at(split, 0), forward(), loopStart, forward().getOpposite(), TURNOUT_SPEED, 0, Kind.TRACK));
            rails.add(new RailSpec(loopStart, forward(), loopEnd, forward().getOpposite(), 0, 0, Kind.PLATFORM));
            rails.add(new RailSpec(loopEnd, forward(), at(merge, 0), forward().getOpposite(), TURNOUT_SPEED, 0, Kind.TRACK));
            rails.add(new RailSpec(at(split, 0), forward(), at(merge, 0), forward().getOpposite(), MAIN_SPEED, 0, Kind.TRACK));
            stops.computeIfAbsent(key + suffix, ignored -> new StopSpec(name)).platforms.add(new Position[]{loopStart, loopEnd});
            cursor = merge;
        }

        private void siding(String depot, long entry, long sidingStart, long sidingEnd, long exit, int count, int first) {
            final long d = direction();
            if (pendingSidings.isEmpty()) {
                advanceTo(entry);
            }
            for (int i = 0; i < count; i++) {
                final long offset = 14 + 6L * (first + i);
                final Position start = at(sidingStart, offset);
                final Position end = at(sidingEnd, offset);
                rails.add(new RailSpec(at(entry, 0), forward(), start, forward().getOpposite(), TURNOUT_SPEED, 0, Kind.TRACK));
                rails.add(new RailSpec(end, forward(), at(exit, 0), forward().getOpposite(), TURNOUT_SPEED, 0, Kind.TRACK));
                sidings.add(new SidingSpec(depot, start.getX(), start.getZ(), end.getX(), end.getZ(), y));
            }
            pendingSidings.add(new long[]{exit});
            if ((exit - cursor) * d > 0 && pendingSidings.size() >= 2) {
                advanceTo(exit);
                pendingSidings.clear();
            }
        }
    }

    private String create(Simulator simulator) {
        final List<VehicleCar> cars = new ArrayList<>();
        for (final Siding siding : simulator.sidings) {
            if (!siding.getVehicleCars().isEmpty()) {
                cars.addAll(siding.getVehicleCars());
                break;
            }
        }
        if (cars.isEmpty()) {
            if (!Boolean.getBoolean("rte.releaseProbe")) return "no existing siding with a train type to copy";
            for (int i = 0; i < 4; i++) {
                //#if MC>=12101
                //$$ cars.add(new VehicleCar("rte-probe", 20, 3, 100, -6, 6, 0, 0));
                //#else
                cars.add(new VehicleCar("rte-probe", 20, 3, -6, 6, 0, 0));
                //#endif
            }
        }
        final UpdateDataRequest railRequest = new UpdateDataRequest(simulator);
        for (final RailSpec spec : rails) {
            railRequest.addRail(spec.toRail());
        }
        for (final SidingSpec spec : sidings) {
            final Position p1 = new Position(spec.x1, spec.y, spec.z1);
            final Position p2 = new Position(spec.x2, spec.y, spec.z2);
            final Angle angle = angleOf(spec.x2 - spec.x1, spec.z2 - spec.z1);
            railRequest.addRail(RailFactory.newSidingRail(p1, angle, p2, angle.getOpposite(), Rail.Shape.QUADRATIC, 0, new ObjectArrayList<>(), TransportMode.TRAIN));
        }
        railRequest.update();

        final UpdateDataRequest areaRequest = new UpdateDataRequest(simulator);
        final Map<String, Station> stations = new LinkedHashMap<>();
        final java.util.Set<String> named = new java.util.HashSet<>();
        final Map<String, Long> platformIds = new LinkedHashMap<>();
        int color = 0x3D8BFD;
        for (final Map.Entry<String, StopSpec> entry : stops.entrySet()) {
            final StopSpec stop = entry.getValue();
            final Station station = stations.computeIfAbsent(stop.name, name -> new Station(simulator));
            long minX = Long.MAX_VALUE;
            long minZ = Long.MAX_VALUE;
            long maxX = Long.MIN_VALUE;
            long maxZ = Long.MIN_VALUE;
            long minY = Long.MAX_VALUE;
            long maxY = Long.MIN_VALUE;
            for (final Position[] positions : stop.platforms) {
                final Platform platform = findPlatform(simulator, positions[0], positions[1]);
                if (platform == null) {
                    return "platform not created for " + stop.name;
                }
                platform.setDwellTime(PLATFORM_DWELL);
                platformIds.put(entry.getKey(), platform.getId());
                for (final Position position : positions) {
                    minX = Math.min(minX, position.getX());
                    minZ = Math.min(minZ, position.getZ());
                    maxX = Math.max(maxX, position.getX());
                    maxZ = Math.max(maxZ, position.getZ());
                    minY = Math.min(minY, position.getY());
                    maxY = Math.max(maxY, position.getY());
                }
            }
            if (named.add(stop.name)) {
                station.setName(stop.name);
                station.setColor(color);
                color = color * 31 + 0x2468AC & 0xFFFFFF;
                station.setCorners(new Position(minX - 12, minY - 4, minZ - 12), new Position(maxX + 12, maxY + 8, maxZ + 12));
            } else {
                station.setCorners(new Position(Math.min(minX - 12, station.getMinX()), Math.min(minY - 4, station.getMinY()), Math.min(minZ - 12, station.getMinZ())),
                    new Position(Math.max(maxX + 12, station.getMaxX()), Math.max(maxY + 8, station.getMaxY()), Math.max(maxZ + 12, station.getMaxZ())));
            }
        }
        stations.values().forEach(areaRequest::addStation);

        final Route outerLocal = route(simulator, "外环普通|Outer Local", 0x2E7D32, platformIds, "N1o", "N2o", "N3o", "N4o", "S1o", "S2o", "S3o", "S4o", "N1o");
        final Route outerExpress = route(simulator, "外环快车|Outer Express", 0xC62828, platformIds, "N1o", "N4o", "S1o", "S4o", "N1o");
        final Route innerLocal = route(simulator, "内环普通|Inner Local", 0x1565C0, platformIds, "N4i", "N3i", "N2i", "N1i", "S4i", "S3i", "S2i", "S1i", "N4i");
        final Route innerExpress = route(simulator, "内环快车|Inner Express", 0xEF6C00, platformIds, "N4i", "N1i", "S4i", "S1i", "N4i");
        final Route branch = route(simulator, "支线|Branch", 0x6A1B9A, platformIds, "N3o", "N4o", "E1A", "E2", "E1B", "N4i", "N3i");
        for (final Route route : java.util.Arrays.asList(outerLocal, outerExpress, innerLocal, innerExpress, branch)) {
            if (route == null) {
                return "missing platform for a route";
            }
        }
        final Map<String, Route> builtRoutes = new LinkedHashMap<>();
        for (final Route route : List.of(outerLocal, outerExpress, innerLocal, innerExpress, branch)) {
            builtRoutes.put(route.getName(), route);
        }
        for (final RouteSpec spec : routes) {
            final Route route = route(simulator, spec.name(), spec.color(), platformIds, spec.keys().toArray(new String[0]));
            if (route == null) {
                return "missing platform for " + spec.name();
            }
            builtRoutes.put(spec.name(), route);
        }
        builtRoutes.values().forEach(areaRequest::addRoute);

        final Map<String, Depot> depots = new LinkedHashMap<>();
        final Map<String, DepotSpec> allDepots = new LinkedHashMap<>(depotSpecs);
        allDepots.put("测试外环普通车厂|Outer Local Depot", new DepotSpec(outerLocal.getName(), true, 4));
        allDepots.put("测试外环快车车厂|Outer Express Depot", new DepotSpec(outerExpress.getName(), true, 4));
        allDepots.put("测试内环普通车厂|Inner Local Depot", new DepotSpec(innerLocal.getName(), true, 4));
        allDepots.put("测试内环快车车厂|Inner Express Depot", new DepotSpec(innerExpress.getName(), true, 4));
        allDepots.put("测试支线车厂|Branch Depot", new DepotSpec(branch.getName(), false, 4));
        for (final SidingSpec spec : sidings) {
            final Depot depot = depots.computeIfAbsent(spec.depot, name -> {
                final Depot created = new Depot(TransportMode.TRAIN, simulator);
                final Route depotRoute = builtRoutes.get(allDepots.get(name).route());
                created.setName(name);
                created.setColor(depotRoute.getColor());
                created.getRouteIds().add(depotRoute.getId());
                final boolean loop = allDepots.get(name).loop();
                created.setRepeatInfinitely(loop);
                created.setUseRealTime(false);
                for (int hour = 0; hour < 24; hour++) {
                    created.setFrequency(hour, loop ? 8 : 6);
                }
                created.setCorners(new Position(Math.min(spec.x1, spec.x2) - 2, spec.y - 4, Math.min(spec.z1, spec.z2) - 2), new Position(Math.max(spec.x1, spec.x2) + 2, spec.y + 8, Math.max(spec.z1, spec.z2) + 2));
                return created;
            });
            depot.setCorners(new Position(Math.min(depot.getMinX(), Math.min(spec.x1, spec.x2) - 2), spec.y - 4, Math.min(depot.getMinZ(), Math.min(spec.z1, spec.z2) - 2)),
                new Position(Math.max(depot.getMaxX(), Math.max(spec.x1, spec.x2) + 2), spec.y + 8, Math.max(depot.getMaxZ(), Math.max(spec.z1, spec.z2) + 2)));
            final Siding siding = findSiding(simulator, new Position(spec.x1, spec.y, spec.z1), new Position(spec.x2, spec.y, spec.z2));
            if (siding == null) {
                return "siding not created at " + spec.x1 + "," + spec.z1;
            }
            siding.setVehicleCars(new ObjectArrayList<>(cars));
            siding.setUnlimitedVehicles(false);
            siding.setMaxVehicles(allDepots.get(spec.depot).maxVehicles());
        }
        depots.values().forEach(areaRequest::addDepot);
        areaRequest.update();
        simulator.sync();
        Depot.generateDepots(simulator, new ObjectArrayList<>(depots.values()));
        cn.jstxjf_.rte.web.DispatchService.STATE.setRoutePriority(outerExpress.getId(), 1);
        cn.jstxjf_.rte.web.DispatchService.STATE.setRoutePriority(innerExpress.getId(), 1);
        for (final RouteSpec spec : routes) {
            cn.jstxjf_.rte.web.DispatchService.STATE.setRoutePriority(builtRoutes.get(spec.name()).getId(), spec.priority());
        }
        return "built " + (rails.size() + sidings.size()) + " rails, " + stations.size() + " stations, " + builtRoutes.size() + " routes, " + depots.size() + " depots";
    }

    private static Route route(Simulator simulator, String name, int color, Map<String, Long> platformIds, String... keys) {
        final Route route = new Route(TransportMode.TRAIN, simulator);
        route.setName(name);
        route.setColor(color);
        for (final String key : keys) {
            final Long id = platformIds.get(key);
            if (id == null) {
                RTE.LOGGER.warn("[TestNetwork] missing platform {}", key);
                return null;
            }
            route.getRoutePlatforms().add(new RoutePlatformData(id));
        }
        return route;
    }

    private static Platform findPlatform(Simulator simulator, Position p1, Position p2) {
        for (final Platform platform : simulator.platforms) {
            if (platform.containsPos(p1) && platform.containsPos(p2)) {
                return platform;
            }
        }
        return null;
    }

    private static Siding findSiding(Simulator simulator, Position p1, Position p2) {
        for (final Siding siding : simulator.sidings) {
            if (siding.containsPos(p1) && siding.containsPos(p2)) {
                return siding;
            }
        }
        return null;
    }

    enum Kind {TRACK, PLATFORM}

    record RailSpec(Position p1, Angle a1, Position p2, Angle a2, long forward, long backward, Kind kind) {

        private Rail toRail() {
            if (kind == Kind.PLATFORM) {
                return RailFactory.newPlatformRail(p1, a1, p2, a2, Rail.Shape.QUADRATIC, 0, new ObjectArrayList<>(), TransportMode.TRAIN);
            }
            return RailFactory.newRail(p1, a1, p2, a2, Rail.Shape.QUADRATIC, 0, new ObjectArrayList<>(), forward, backward, false, false, true, false, true, TransportMode.TRAIN);
        }
    }

    record SidingSpec(String depot, long x1, long z1, long x2, long z2, long y) {
    }

    record RouteSpec(String name, int color, int priority, List<String> keys) {
    }

    record DepotSpec(String route, boolean loop, int maxVehicles) {
    }

    static final class StopSpec {

        final String name;
        final List<Position[]> platforms = new ArrayList<>();

        StopSpec(String name) {
            this.name = name;
        }
    }
}
