package cn.jstxjf_.rte.web.core;

import java.util.List;

public record MapSnapshot(String dimension, long version, long builtAtMillis, List<RailShape> rails, List<AreaShape> stations,
                          List<AreaShape> depots, List<SavedRailShape> platforms, List<SavedRailShape> sidings, List<RouteShape> routes,
                          java.util.Map<String, Integer> railColors) {

    public MapSnapshot(String dimension, long version, long builtAtMillis, List<RailShape> rails, List<AreaShape> stations,
                       List<AreaShape> depots, List<SavedRailShape> platforms, List<SavedRailShape> sidings, List<RouteShape> routes) {
        this(dimension, version, builtAtMillis, rails, stations, depots, platforms, sidings, routes, java.util.Map.of());
    }

    public static final int LOD_COUNT = 4;

    public boolean sameContent(MapSnapshot other) {
        return other != null && dimension.equals(other.dimension) && rails.equals(other.rails) && stations.equals(other.stations)
            && depots.equals(other.depots) && platforms.equals(other.platforms) && sidings.equals(other.sidings) && routes.equals(other.routes)
            && railColors.equals(other.railColors);
    }

    public static MapSnapshot empty(String dimension) {
        return new MapSnapshot(dimension, 0, 0, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    public record RailShape(String id, String typeKey, int speedLimitKph, boolean oneWay, String transportMode,
                            double minX, double minZ, double maxX, double maxZ, double[][] lods) {
    }

    public record AreaShape(String id, String name, int color, String transportMode,
                            long minX, long minZ, long maxX, long maxZ, long minY, long maxY) {
    }

    public record SavedRailShape(String id, String name, String areaId, long dwellMillis, double[] points) {
    }

    public record RouteShape(String id, String name, int color, String routeType, boolean hidden, List<String> platformIds) {
    }
}
