package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.data.RailExtraSupplier;
import cn.jstxjf_.rte.mixin.RailAccessor;
import cn.jstxjf_.rte.mixin.SavedRailBaseAccessor;
import cn.jstxjf_.rte.util.RailRebuildHelper;
import cn.jstxjf_.rte.web.core.MapSnapshot;
import cn.jstxjf_.rte.web.core.PolylineSimplifier;
import cn.jstxjf_.rte.web.core.RailDeduplicator;
import net.minecraft.world.phys.Vec3;
import org.mtr.core.data.Platform;
import org.mtr.core.data.Position;
import org.mtr.core.data.Rail;
import org.mtr.core.data.SavedRailBase;
import org.mtr.core.simulation.Simulator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class RailShapeExporter {

    private static final double MIN_STEP = 0.25;
    private static final int MAX_SAMPLES = 2048;
    private static final double[] EMPTY = new double[0];
    private static final Map<String, Map<Rail, CachedRail>> CACHES = new java.util.HashMap<>();

    private RailShapeExporter() {
    }

    public static synchronized void clear() {
        CACHES.clear();
    }

    public static synchronized List<MapSnapshot.RailShape> export(String dimension, Simulator simulator, Map<Rail, MapSnapshot.RailShape> shapesByRail) {
        final Map<Rail, CachedRail> cache = CACHES.computeIfAbsent(dimension, ignored -> new IdentityHashMap<>());
        final List<MapSnapshot.RailShape> shapes = new ArrayList<>();
        final Set<String> seen = new HashSet<>();
        final Set<Rail> alive = Collections.newSetFromMap(new IdentityHashMap<>());
        int skipped = 0;
        for (final Rail rail : simulator.rails) {
            if (rail == null) {
                continue;
            }
            final RailAccessor accessor = (RailAccessor) (Object) rail;
            final Position a = accessor.rte$getPosition1();
            final Position b = accessor.rte$getPosition2();
            if (a == null || b == null || !seen.add(RailDeduplicator.key(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ()))) {
                continue;
            }
            alive.add(rail);
            final CachedRail cached = cached(cache, rail);
            if (cached == null) {
                skipped++;
                continue;
            }
            shapesByRail.put(rail, cached.shape());
            shapes.add(cached.shape());
        }
        cache.keySet().retainAll(alive);
        if (skipped > 0) {
            RTE.LOGGER.debug("[WebMap] skipped {} rails without usable geometry", skipped);
        }
        return List.copyOf(shapes);
    }

    public static List<MapSnapshot.SavedRailShape> savedRails(Simulator simulator, Collection<? extends SavedRailBase<?, ?>> items, Map<Rail, MapSnapshot.RailShape> shapesByRail) {
        final List<MapSnapshot.SavedRailShape> shapes = new ArrayList<>(items.size());
        for (final SavedRailBase<?, ?> item : items) {
            if (item == null) {
                continue;
            }
            final SavedRailBaseAccessor accessor = (SavedRailBaseAccessor) (Object) item;
            final MapSnapshot.RailShape shape = shapeBetween(simulator, shapesByRail, accessor.rte$getSavedPosition1(), accessor.rte$getSavedPosition2());
            final double[] points = shape == null ? EMPTY : shape.lods()[0];
            final long dwell = item instanceof Platform platform ? platform.getDwellTime() : 0;
            final String areaId = item.area == null ? "" : item.area.getHexId();
            shapes.add(new MapSnapshot.SavedRailShape(item.getHexId(), item.getName(), areaId, dwell, points));
        }
        return List.copyOf(shapes);
    }

    private static MapSnapshot.RailShape shapeBetween(Simulator simulator, Map<Rail, MapSnapshot.RailShape> shapesByRail, Position first, Position second) {
        if (first == null || second == null) {
            return null;
        }
        final Map<Position, Rail> fromFirst = simulator.positionsToRail.get(first);
        final Rail forward = fromFirst == null ? null : fromFirst.get(second);
        if (forward != null && shapesByRail.containsKey(forward)) {
            return shapesByRail.get(forward);
        }
        final Map<Position, Rail> fromSecond = simulator.positionsToRail.get(second);
        final Rail backward = fromSecond == null ? null : fromSecond.get(first);
        return backward == null ? null : shapesByRail.get(backward);
    }

    private static CachedRail cached(Map<Rail, CachedRail> cache, Rail rail) {
        final RailExtraSupplier extra = (RailExtraSupplier) (Object) rail;
        final double length = extra.getLength();
        final Vec3 middle = Double.isFinite(length) && length > 0 ? extra.getPosition(length / 2) : null;
        final CachedRail existing = cache.get(rail);
        if (existing != null && existing.length() == length && Objects.equals(existing.middle(), middle)) {
            return existing;
        }
        final double[] points = sample(extra, length);
        if (points.length < 6) {
            cache.remove(rail);
            return null;
        }
        final double[][] lods = new double[MapSnapshot.LOD_COUNT][];
        for (int i = 0; i < MapSnapshot.LOD_COUNT; i++) {
            lods[i] = PolylineSimplifier.simplify(points, PolylineSimplifier.LOD_TOLERANCES[i]);
        }
        double minX = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (int i = 0; i < lods[0].length; i += 3) {
            minX = Math.min(minX, lods[0][i]);
            maxX = Math.max(maxX, lods[0][i]);
            minZ = Math.min(minZ, lods[0][i + 2]);
            maxZ = Math.max(maxZ, lods[0][i + 2]);
        }
        final RailAccessor accessor = (RailAccessor) (Object) rail;
        final boolean oneWay = accessor.rte$getSpeedLimit1() <= 0 || accessor.rte$getSpeedLimit2() <= 0;
        final MapSnapshot.RailShape shape = new MapSnapshot.RailShape(rail.getHexId(), RailRebuildHelper.getStoredOrInferredRailTypeName(rail),
            RailRebuildHelper.getStoredOrCurrentSpeedLimitKph(rail), oneWay, extra.getExtraTransportMode().toString(), minX, minZ, maxX, maxZ, lods);
        final CachedRail created = new CachedRail(length, middle, shape);
        cache.put(rail, created);
        return created;
    }

    private static double[] sample(RailExtraSupplier rail, double length) {
        if (!Double.isFinite(length) || length <= 0) {
            return EMPTY;
        }
        final double step = Math.max(MIN_STEP, length / MAX_SAMPLES);
        final int segments = Math.max(1, (int) Math.ceil(length / step));
        final double[] points = new double[(segments + 1) * 3];
        int count = 0;
        for (int i = 0; i <= segments; i++) {
            final Vec3 position = rail.getPosition(Math.min(length, i * step));
            if (position == null || !Double.isFinite(position.x) || !Double.isFinite(position.y) || !Double.isFinite(position.z)) {
                continue;
            }
            points[count++] = position.x;
            points[count++] = position.y;
            points[count++] = position.z;
        }
        return Arrays.copyOf(points, count);
    }

    private record CachedRail(double length, Vec3 middle, MapSnapshot.RailShape shape) {
    }
}
