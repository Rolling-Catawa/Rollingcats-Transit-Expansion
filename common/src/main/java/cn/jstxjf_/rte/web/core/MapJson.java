package cn.jstxjf_.rte.web.core;

import org.mtr.libraries.com.google.gson.JsonArray;
import org.mtr.libraries.com.google.gson.JsonObject;

import java.util.List;

public final class MapJson {

    private MapJson() {
    }

    public static String rails(MapSnapshot snapshot, BoundingBox box, int lod) {
        final JsonObject root = header(snapshot);
        root.addProperty("lod", lod);
        final JsonArray rails = new JsonArray();
        for (final MapSnapshot.RailShape rail : snapshot.rails()) {
            if (!box.intersects(rail.minX(), rail.minZ(), rail.maxX(), rail.maxZ())) {
                continue;
            }
            final JsonObject item = new JsonObject();
            item.addProperty("id", rail.id());
            item.addProperty("type", rail.typeKey());
            item.addProperty("speed", rail.speedLimitKph());
            item.addProperty("oneWay", rail.oneWay());
            item.addProperty("mode", rail.transportMode());
            final Integer routeColor = snapshot.railColors().get(rail.id());
            if (routeColor != null) {
                item.addProperty("rc", routeColor);
            }
            item.add("p", points(rail.lods()[lod]));
            rails.add(item);
        }
        root.add("rails", rails);
        return root.toString();
    }

    public static String areas(MapSnapshot snapshot, String resource) {
        final JsonObject root = header(snapshot);
        final JsonArray items = new JsonArray();
        switch (resource) {
            case "stations" -> snapshot.stations().forEach(area -> items.add(area(area)));
            case "depots" -> snapshot.depots().forEach(area -> items.add(area(area)));
            case "platforms" -> snapshot.platforms().forEach(savedRail -> items.add(savedRail(savedRail)));
            case "sidings" -> snapshot.sidings().forEach(savedRail -> items.add(savedRail(savedRail)));
            case "routes" -> snapshot.routes().forEach(route -> items.add(route(route)));
            default -> throw new IllegalArgumentException(resource);
        }
        root.add(resource, items);
        return root.toString();
    }

    public static String error(String code) {
        final JsonObject root = new JsonObject();
        root.addProperty("error", code);
        return root.toString();
    }

    private static JsonObject header(MapSnapshot snapshot) {
        final JsonObject root = new JsonObject();
        root.addProperty("version", snapshot.version());
        root.addProperty("dimension", snapshot.dimension());
        return root;
    }

    private static JsonObject area(MapSnapshot.AreaShape area) {
        final JsonObject item = new JsonObject();
        item.addProperty("id", area.id());
        item.addProperty("name", area.name());
        item.addProperty("color", area.color());
        item.addProperty("transportMode", area.transportMode());
        item.addProperty("minX", area.minX());
        item.addProperty("minZ", area.minZ());
        item.addProperty("maxX", area.maxX());
        item.addProperty("maxZ", area.maxZ());
        item.addProperty("minY", area.minY());
        item.addProperty("maxY", area.maxY());
        return item;
    }

    private static JsonObject savedRail(MapSnapshot.SavedRailShape savedRail) {
        final JsonObject item = new JsonObject();
        item.addProperty("id", savedRail.id());
        item.addProperty("name", savedRail.name());
        item.addProperty("areaId", savedRail.areaId());
        item.addProperty("dwellMillis", savedRail.dwellMillis());
        item.add("points", points(savedRail.points()));
        return item;
    }

    private static JsonObject route(MapSnapshot.RouteShape route) {
        final JsonObject item = new JsonObject();
        item.addProperty("id", route.id());
        item.addProperty("name", route.name());
        item.addProperty("color", route.color());
        item.addProperty("routeType", route.routeType());
        item.addProperty("hidden", route.hidden());
        item.add("platformIds", strings(route.platformIds()));
        return item;
    }

    private static JsonArray points(double[] values) {
        final JsonArray array = new JsonArray();
        for (final double value : values) {
            array.add(Math.round(value * 100) / 100.0);
        }
        return array;
    }

    private static JsonArray strings(List<String> values) {
        final JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }
}
