package cn.jstxjf_.rte.web.core;

import org.mtr.libraries.com.google.gson.JsonArray;
import org.mtr.libraries.com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MapSearch {

    public static final int MAX_QUERY_LENGTH = 64;
    private static final Pattern COORDINATES = Pattern.compile("^\\s*(-?\\d+(?:\\.\\d+)?)[\\s,]+(-?\\d+(?:\\.\\d+)?)(?:[\\s,]+(-?\\d+(?:\\.\\d+)?))?\\s*$");

    private MapSearch() {
    }

    public static String search(MapSnapshot snapshot, TrainSnapshot trains, String query, int limit) {
        final List<Hit> hits = new ArrayList<>();
        final String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (!needle.isEmpty() && needle.length() <= MAX_QUERY_LENGTH) {
            final Matcher matcher = COORDINATES.matcher(needle);
            if (matcher.matches()) {
                final double x = Double.parseDouble(matcher.group(1));
                final double z = Double.parseDouble(matcher.group(matcher.group(3) == null ? 2 : 3));
                hits.add(new Hit("coordinate", "", needle, 0, x, z, 0));
            }
            for (final MapSnapshot.AreaShape station : snapshot.stations()) {
                addArea(hits, "station", station, needle);
            }
            for (final MapSnapshot.AreaShape depot : snapshot.depots()) {
                addArea(hits, "depot", depot, needle);
            }
            for (final MapSnapshot.RouteShape route : snapshot.routes()) {
                final int score = score(route.name(), needle);
                if (score > 0 && !route.hidden()) {
                    hits.add(new Hit("route", route.id(), route.name(), route.color(), Double.NaN, Double.NaN, score));
                }
            }
            for (final TrainSnapshot.Train train : trains.trains()) {
                final int score = Math.max(Math.max(score(train.routeName(), needle), score(train.destination(), needle)), train.id().equals(needle) ? 100 : 0);
                if (score > 0 && !train.cars().isEmpty()) {
                    final TrainSnapshot.Car head = train.cars().get(0);
                    hits.add(new Hit("train", train.id(), train.routeName() + " → " + train.destination(), train.color(), head.x(), head.z(), score - 1));
                }
            }
        }
        hits.sort(Comparator.comparingInt(Hit::score).reversed().thenComparing(Hit::name));
        final JsonArray array = new JsonArray();
        for (int i = 0; i < Math.min(limit, hits.size()); i++) {
            final Hit hit = hits.get(i);
            final JsonObject item = new JsonObject();
            item.addProperty("kind", hit.kind());
            item.addProperty("id", hit.id());
            item.addProperty("name", hit.name());
            item.addProperty("color", hit.color());
            if (!Double.isNaN(hit.x())) {
                item.addProperty("x", hit.x());
                item.addProperty("z", hit.z());
            }
            array.add(item);
        }
        final JsonObject root = new JsonObject();
        root.add("results", array);
        return root.toString();
    }

    static int score(String name, String needle) {
        if (name == null || name.isEmpty()) {
            return 0;
        }
        int best = 0;
        final String whole = name.toLowerCase(Locale.ROOT).replace('|', ' ');
        if (whole.equals(needle)) {
            return 100;
        }
        for (final String part : name.toLowerCase(Locale.ROOT).split("\\|")) {
            final String trimmed = part.trim();
            if (trimmed.equals(needle)) {
                best = Math.max(best, 90);
            } else if (trimmed.startsWith(needle)) {
                best = Math.max(best, 70);
            } else if (trimmed.contains(needle)) {
                best = Math.max(best, 50);
            }
        }
        if (best == 0 && whole.contains(needle)) {
            best = 40;
        }
        return best;
    }

    private static void addArea(List<Hit> hits, String kind, MapSnapshot.AreaShape area, String needle) {
        final int score = score(area.name(), needle);
        if (score > 0) {
            hits.add(new Hit(kind, area.id(), area.name(), area.color(), (area.minX() + area.maxX()) / 2.0, (area.minZ() + area.maxZ()) / 2.0, score));
        }
    }

    private record Hit(String kind, String id, String name, int color, double x, double z, int score) {
    }
}
