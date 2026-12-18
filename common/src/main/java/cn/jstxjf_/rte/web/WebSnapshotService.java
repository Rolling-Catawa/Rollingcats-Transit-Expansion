package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.web.core.MapSnapshot;
import cn.jstxjf_.rte.web.core.SnapshotStore;
import net.minecraft.server.level.ServerLevel;
import org.mtr.core.data.AreaBase;
import org.mtr.core.data.Rail;
import org.mtr.core.data.Route;
import org.mtr.core.data.RoutePlatformData;
import org.mtr.core.simulation.Simulator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public final class WebSnapshotService {

    private static final int INTERVAL_TICKS = 20;
    private static final SnapshotStore STORE = new SnapshotStore();
    private static final AtomicLong VERSION = new AtomicLong();
    private static final Map<String, String> PLAYERS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final cn.jstxjf_.rte.web.core.WebActivity ACTIVITY = new cn.jstxjf_.rte.web.core.WebActivity(60_000);
    private static final java.util.Set<String> BUILT = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static volatile boolean mounted;
    private static volatile Runnable streamShutdown = () -> {
    };

    private WebSnapshotService() {
    }

    public static void setStreamShutdown(Runnable shutdown) {
        streamShutdown = shutdown;
    }

    public static boolean isMounted() {
        return mounted;
    }

    public static void markMounted() {
        mounted = true;
    }

    public static void touch() {
        ACTIVITY.touch(System.currentTimeMillis());
    }

    public static boolean isActive() {
        return ACTIVITY.isActive(System.currentTimeMillis());
    }

    public static SnapshotStore store() {
        return STORE;
    }

    public static String players(String dimension) {
        return PLAYERS.getOrDefault(dimension, "{\"enabled\":true,\"players\":[]}");
    }

    public static void tick(ServerLevel level) {
        if (!mounted || !cn.jstxjf_.rte.RTEConfig.webMapEnabled) {
            return;
        }
        DispatchService.tick(level);
        if (level.getGameTime() % INTERVAL_TICKS != 0) {
            return;
        }
        cn.jstxjf_.rte.data.FreeConsistService.warmSwitches(level);
        if (!isActive() && !cn.jstxjf_.rte.RTEConfig.crossingInterlock && BUILT.contains(dimensionKey(level))) {
            return;
        }
        if (cn.jstxjf_.rte.RTEConfig.webMapShowPlayers) {
            final org.mtr.libraries.com.google.gson.JsonArray players = new org.mtr.libraries.com.google.gson.JsonArray();
            for (final net.minecraft.server.level.ServerPlayer player : level.players()) {
                if (player.isSpectator()) {
                    continue;
                }
                final org.mtr.libraries.com.google.gson.JsonObject item = new org.mtr.libraries.com.google.gson.JsonObject();
                item.addProperty("name", player.getGameProfile().getName());
                item.addProperty("x", Math.round(player.getX() * 10) / 10.0);
                item.addProperty("y", Math.round(player.getY()));
                item.addProperty("z", Math.round(player.getZ() * 10) / 10.0);
                item.addProperty("yaw", Math.round(player.getYRot()));
                players.add(item);
            }
            final org.mtr.libraries.com.google.gson.JsonObject root = new org.mtr.libraries.com.google.gson.JsonObject();
            root.addProperty("enabled", true);
            root.add("players", players);
            PLAYERS.put(dimensionKey(level), root.toString());
        }
        try {
            final Simulator simulator = cn.jstxjf_.rte.bridge.MtrBridge.simulator(level);
            if (simulator == null) {
                return;
            }
            final String dimension = dimensionKey(level);
            final MapSnapshot previous = STORE.get(dimension);
            final MapSnapshot built = build(dimension, simulator, previous.version());
            BUILT.add(dimension);
            if (!built.sameContent(previous)) {
                STORE.publish(new MapSnapshot(dimension, VERSION.incrementAndGet(), built.builtAtMillis(), built.rails(), built.stations(),
                    built.depots(), built.platforms(), built.sidings(), built.routes(), built.railColors()));
                final List<cn.jstxjf_.rte.web.core.CrossingDetector.RailLine> lines = new ArrayList<>(built.rails().size());
                for (final MapSnapshot.RailShape rail : built.rails()) {
                    lines.add(new cn.jstxjf_.rte.web.core.CrossingDetector.RailLine(rail.id(), rail.lods()[0]));
                }
                final Map<String, java.util.Set<String>> crossings = cn.jstxjf_.rte.web.core.CrossingDetector.find(lines);
                DispatchService.setCrossings(dimension, crossings);
                RTE.LOGGER.info("[Dispatch] {} rails in {} cross another rail at the same height", crossings.size(), dimension);
            }
        } catch (Exception e) {
            RTE.LOGGER.debug("[WebMap] snapshot failed", e);
        }
    }

    public static void onServerStopping() {
        WebStorage.onServerStopping();
        PLAYERS.clear();
        ACTIVITY.clear();
        BUILT.clear();
        STORE.clear();
        RailShapeExporter.clear();
        TrainSnapshotService.clear();
        TerrainService.shutdown();
        streamShutdown.run();
    }

    public static String dimensionKey(ServerLevel level) {
        return level.dimension().location().toString();
    }

    private static MapSnapshot build(String dimension, Simulator simulator, long version) {
        final long started = System.nanoTime();
        final Map<Rail, MapSnapshot.RailShape> geometry = new IdentityHashMap<>();
        final List<MapSnapshot.RailShape> rails = RailShapeExporter.export(dimension, simulator, geometry);
        final MapSnapshot snapshot = new MapSnapshot(dimension, version, System.currentTimeMillis(),
            rails, areas(simulator.stations), areas(simulator.depots),
            RailShapeExporter.savedRails(simulator, simulator.platforms, geometry),
            RailShapeExporter.savedRails(simulator, simulator.sidings, geometry), routes(simulator.routes), railColors(simulator));
        RTE.LOGGER.debug("[WebMap] snapshot {} rails={} built in {} ms", dimension, rails.size(), (System.nanoTime() - started) / 1_000_000);
        return snapshot;
    }

    private static Map<String, Integer> railColors(Simulator simulator) {
        final List<cn.jstxjf_.rte.web.core.RailRouteColors.RouteUse> uses = new ArrayList<>();
        for (final org.mtr.core.data.Depot depot : simulator.depots) {
            final List<String> railIds = new ArrayList<>();
            for (final org.mtr.core.data.PathData pathData : depot.getPath()) {
                final Rail rail = pathData.getRail();
                if (rail != null) {
                    railIds.add(rail.getHexId());
                }
            }
            if (railIds.isEmpty()) {
                continue;
            }
            for (final long routeId : depot.getRouteIds()) {
                final Route route = simulator.routeIdMap.get(routeId);
                if (route != null) {
                    uses.add(new cn.jstxjf_.rte.web.core.RailRouteColors.RouteUse(routeId, route.getName(), route.getColor(), route.getRoutePlatforms().size(), railIds));
                }
            }
        }
        return Map.copyOf(cn.jstxjf_.rte.web.core.RailRouteColors.assign(uses));
    }

    private static List<MapSnapshot.AreaShape> areas(Collection<? extends AreaBase<?, ?>> areas) {
        final List<MapSnapshot.AreaShape> shapes = new ArrayList<>(areas.size());
        for (final AreaBase<?, ?> area : areas) {
            if (area == null || !area.isValid()) {
                continue;
            }
            shapes.add(new MapSnapshot.AreaShape(area.getHexId(), area.getName(), area.getColor(), area.getTransportMode().toString(),
                area.getMinX(), area.getMinZ(), area.getMaxX(), area.getMaxZ(), area.getMinY(), area.getMaxY()));
        }
        return List.copyOf(shapes);
    }

    private static List<MapSnapshot.RouteShape> routes(Collection<Route> routes) {
        final List<MapSnapshot.RouteShape> shapes = new ArrayList<>(routes.size());
        for (final Route route : routes) {
            if (route == null) {
                continue;
            }
            final List<String> platformIds = new ArrayList<>();
            for (final RoutePlatformData data : route.getRoutePlatforms()) {
                if (data != null && data.getPlatform() != null) {
                    platformIds.add(data.getPlatform().getHexId());
                }
            }
            shapes.add(new MapSnapshot.RouteShape(route.getHexId(), route.getName(), route.getColor(), route.getRouteType().toString(),
                route.getHidden(), List.copyOf(platformIds)));
        }
        return List.copyOf(shapes);
    }
}
