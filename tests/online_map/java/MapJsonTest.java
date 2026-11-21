import cn.jstxjf_.rte.web.core.BoundingBox;
import cn.jstxjf_.rte.web.core.MapJson;
import cn.jstxjf_.rte.web.core.MapSnapshot;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.mtr.libraries.com.google.gson.JsonParser;

import java.util.List;

public class MapJsonTest {

    public static void main(String[] args) {
        final double[][] insideLods = {{0, 64, 0, 1.234, 64, 1, 2, 64, 2}, {0, 64, 0, 2, 64, 2}, {0, 64, 0, 2, 64, 2}, {0, 64, 0, 2, 64, 2}};
        final double[][] outsideLods = {{500, 64, 500, 510, 64, 510}, {500, 64, 500, 510, 64, 510}, {500, 64, 500, 510, 64, 510}, {500, 64, 500, 510, 64, 510}};
        final MapSnapshot.RailShape inside = new MapSnapshot.RailShape("in", "rte_platform", 80, true, "TRAIN", 0, 0, 2, 2, insideLods);
        final MapSnapshot.RailShape outside = new MapSnapshot.RailShape("out", "rte_main", 160, false, "TRAIN", 500, 500, 510, 510, outsideLods);
        final MapSnapshot snapshot = new MapSnapshot("minecraft:overworld", 12, 0, List.of(inside, outside),
            List.of(new MapSnapshot.AreaShape("s1", "中央站|Central", 0xFF0000, "TRAIN", 0, 0, 20, 30, 60, 70)),
            List.of(), List.of(), List.of(), List.of(new MapSnapshot.RouteShape("r1", "1号线", 0x00FF00, "NORMAL", false, List.of("p1", "p2"))));

        final JsonObject rails = JsonParser.parseString(MapJson.rails(snapshot, BoundingBox.parse("-10,-10,10,10").orElseThrow(), 0)).getAsJsonObject();
        check(rails.get("version").getAsLong() == 12, "version");
        check(rails.get("dimension").getAsString().equals("minecraft:overworld"), "dimension");
        check(rails.get("lod").getAsInt() == 0, "lod");
        check(rails.getAsJsonArray("rails").size() == 1, "only rails inside the viewport");
        final JsonObject rail = rails.getAsJsonArray("rails").get(0).getAsJsonObject();
        check(rail.get("id").getAsString().equals("in"), "rail id");
        check(rail.get("type").getAsString().equals("rte_platform"), "rail type");
        check(rail.get("speed").getAsInt() == 80, "rail speed");
        check(rail.get("oneWay").getAsBoolean(), "rail one way");
        check(rail.get("mode").getAsString().equals("TRAIN"), "rail mode");
        check(rail.getAsJsonArray("p").size() == 9, "points of the requested lod");
        check(rail.getAsJsonArray("p").get(3).getAsDouble() == 1.23, "points rounded to two decimals");

        check(!rail.has("rc"), "rails without a route have no route colour");
        final MapSnapshot coloured = new MapSnapshot("minecraft:overworld", 12, 0, List.of(inside), List.of(), List.of(), List.of(), List.of(), List.of(), java.util.Map.of("in", 0x123456));
        final JsonObject colouredRail = JsonParser.parseString(MapJson.rails(coloured, BoundingBox.parse("-10,-10,10,10").orElseThrow(), 0)).getAsJsonObject().getAsJsonArray("rails").get(0).getAsJsonObject();
        check(colouredRail.get("rc").getAsInt() == 0x123456, "route colour of a rail");

        final JsonObject lod3 = JsonParser.parseString(MapJson.rails(snapshot, BoundingBox.parse("-10,-10,10,10").orElseThrow(), 3)).getAsJsonObject();
        check(lod3.getAsJsonArray("rails").get(0).getAsJsonObject().getAsJsonArray("p").size() == 6, "lod three points");

        check(MapJson.error("bad_bbox").equals("{\"error\":\"bad_bbox\"}"), "error body");

        final JsonObject stations = JsonParser.parseString(MapJson.areas(snapshot, "stations")).getAsJsonObject();
        final JsonObject station = stations.getAsJsonArray("stations").get(0).getAsJsonObject();
        check(station.get("name").getAsString().equals("中央站|Central"), "station name");
        check(station.get("maxZ").getAsLong() == 30 && station.get("minY").getAsLong() == 60, "station bounds");
        check(stations.get("version").getAsLong() == 12, "areas version");

        final JsonObject routes = JsonParser.parseString(MapJson.areas(snapshot, "routes")).getAsJsonObject();
        check(routes.getAsJsonArray("routes").get(0).getAsJsonObject().getAsJsonArray("platformIds").size() == 2, "route platforms");

        final JsonObject empty = JsonParser.parseString(MapJson.areas(MapSnapshot.empty("x"), "stations")).getAsJsonObject();
        check(empty.getAsJsonArray("stations").isEmpty(), "empty stations");
        System.out.println("MapJsonTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
