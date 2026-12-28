package cn.jstxjf_.rte.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FreeConsistClient {

    private static final long STALE_MILLIS = 2000;
    private static final long FRAME_MILLIS = 200;

    private static volatile String dimension = "";
    private static volatile Map<String, double[]> previous = Map.of();
    private static volatile Map<String, double[]> current = Map.of();
    private static volatile Map<String, Boolean> powered = Map.of();
    private static volatile long updatedAt;
    private static volatile Map<Long, View> views = Map.of();
    private static volatile Map<String, double[]> previousBogies = Map.of();
    private static volatile Map<String, double[]> currentBogies = Map.of();
    private static volatile Map<String, Identity> identities = Map.of();
    private static volatile Map<String, long[]> sources = Map.of();
    private static volatile Map<String, Definition> definitions = Map.of();
    private static volatile Map<String, Map<String, Double>> parts = Map.of();

    private FreeConsistClient() {
    }

    public static void update(String dimensionKey, String json) {
        final Map<String, double[]> cars = new HashMap<>();
        final Map<String, Boolean> poweredCars = new HashMap<>();
        final Map<Long, View> consistViews = new HashMap<>();
        final Map<String, double[]> bogies = new HashMap<>();
        final Map<String, Identity> carIdentities = new HashMap<>();
        final Map<String, long[]> carSources = new HashMap<>();
        final Map<String, Definition> carDefinitions = new HashMap<>();
        final Map<String, Map<String, Double>> carParts = new HashMap<>();
        try {
            for (final JsonElement element : JsonParser.parseString(json).getAsJsonArray()) {
                final JsonObject consist = element.getAsJsonObject();
                final long id = consist.get("id").getAsLong();
                final JsonArray list = consist.getAsJsonArray("cars");
                final List<String> branches = new ArrayList<>();
                if (consist.has("jb")) {
                    for (final JsonElement side : consist.getAsJsonArray("jb")) {
                        branches.add(side.getAsString());
                    }
                }
                consistViews.put(id, new View(id, consist.get("speed").getAsDouble(), consist.has("dir") ? consist.get("dir").getAsInt() : 1, list.size(),
                    List.copyOf(branches), consist.has("js") ? consist.get("js").getAsInt() : -1, consist.has("jd") ? consist.get("jd").getAsDouble() : -1,
                    consist.has("lim") ? consist.get("lim").getAsDouble() : Double.NaN,
                    number(consist, "nl"), number(consist, "nld"), consist.has("ps") ? consist.get("ps").getAsString() : null, number(consist, "psd"),
                    number(consist, "gr"), number(consist, "ap"), number(consist, "ab"),
                    consist.has("dv") && consist.get("dv").getAsBoolean(), number(consist, "ms"), number(consist, "tf"), number(consist, "bf")));
                for (int i = 0; i < list.size(); i++) {
                    final JsonObject car = list.get(i).getAsJsonObject();
                    final JsonArray xyz = car.getAsJsonArray("xyz");
                    final double[] points = new double[6];
                    for (int j = 0; j < 6; j++) {
                        points[j] = xyz.get(j).getAsDouble();
                    }
                    final String key = id + ":" + i;
                    if (car.has("uid")) {
                        carIdentities.put(key, new Identity(car.get("uid").getAsLong(), car.has("rev") && car.get("rev").getAsBoolean()));
                    }
                    if (car.has("bg")) {
                        final JsonArray bg = car.getAsJsonArray("bg");
                        final double[] bogiePoints = new double[bg.size()];
                        for (int j = 0; j < bogiePoints.length; j++) {
                            bogiePoints[j] = bg.get(j).getAsDouble();
                        }
                        bogies.put(key, bogiePoints);
                    }
                    if (car.has("vc") && car.has("t")) {
                        final JsonArray vc = car.getAsJsonArray("vc");
                        carDefinitions.put(key, new Definition(car.get("t").getAsString(), vc.get(0).getAsDouble(), vc.get(1).getAsDouble(), vc.get(2).getAsDouble(),
                            vc.get(3).getAsDouble(), vc.get(4).getAsDouble(), vc.get(5).getAsDouble()));
                    }
                    if (car.has("s") && car.has("i")) {
                        carSources.put(key, new long[]{car.get("s").getAsLong(), car.get("i").getAsLong()});
                    }
                    cars.put(key, points);
                    poweredCars.put(key, car.get("p").getAsBoolean());
                    if (car.has("pt") && car.get("pt").isJsonObject()) {
                        final Map<String, Double> partValues = new HashMap<>();
                        for (final Map.Entry<String, JsonElement> part : car.getAsJsonObject("pt").entrySet()) {
                            partValues.put(part.getKey(), part.getValue().getAsDouble());
                        }
                        carParts.put(key, partValues);
                    }
                }
            }
        } catch (RuntimeException e) {
            return;
        }
        final boolean sameDimension = dimensionKey.equals(dimension) && System.currentTimeMillis() - updatedAt <= STALE_MILLIS;
        final double shown = progress();
        previous = sameDimension ? remap(displayed(previous, current, shown), identities, carIdentities, true) : cars;
        previousBogies = sameDimension ? remap(displayed(previousBogies, currentBogies, shown), identities, carIdentities, false) : bogies;
        identities = carIdentities;
        currentBogies = bogies;
        sources = carSources;
        definitions = carDefinitions;
        parts = carParts;
        current = cars;
        powered = poweredCars;
        views = consistViews;
        dimension = dimensionKey;
        updatedAt = System.currentTimeMillis();
    }

    private static double progress() {
        return Math.max(0, Math.min(1, (System.currentTimeMillis() - updatedAt) / (double) FRAME_MILLIS));
    }

    private static Map<String, double[]> displayed(Map<String, double[]> before, Map<String, double[]> now, double t) {
        final Map<String, double[]> shown = new HashMap<>(now.size());
        now.forEach((key, target) -> shown.put(key, blend(before.get(key), target, t)));
        return shown;
    }

    // The same physical car may move to another consist or index. Do not interpolate
    // from an unrelated slot, even when both cars come from the same depot definition.
    private static Map<String, double[]> remap(Map<String, double[]> shown, Map<String, Identity> before,
                                               Map<String, Identity> now, boolean endpoints) {
        final Map<Long, String> oldSlots = new HashMap<>();
        before.forEach((key, identity) -> oldSlots.put(identity.id(), key));
        final Map<String, double[]> result = new HashMap<>();
        now.forEach((key, identity) -> {
            final String oldSlot = oldSlots.get(identity.id());
            if (oldSlot == null) {
                return;
            }
            final double[] points = shown.get(oldSlot);
            if (points == null) {
                return;
            }
            if (endpoints && before.get(oldSlot).reversed() != identity.reversed()) {
                result.put(key, new double[]{points[3], points[4], points[5], points[0], points[1], points[2]});
            } else {
                result.put(key, points);
            }
        });
        return result;
    }

    private record Identity(long id, boolean reversed) {}

    public static long carIdentity(long consistId, int index) {
        final Identity identity = identities.get(consistId + ":" + index);
        return identity == null ? 0 : identity.id();
    }

    public static boolean carReversed(long consistId, int index) {
        final Identity identity = identities.get(consistId + ":" + index);
        return identity != null && identity.reversed();
    }

    private static double[] blend(double[] before, double[] now, double t) {
        if (before == null || before.length != now.length) {
            return now;
        }
        final double[] points = new double[now.length];
        for (int i = 0; i < now.length; i++) {
            points[i] = before[i] + (now[i] - before[i]) * t;
        }
        return points;
    }

    public static List<Car> cars(String dimensionKey) {
        final long age = System.currentTimeMillis() - updatedAt;
        if (!dimensionKey.equals(dimension) || age > STALE_MILLIS) {
            return List.of();
        }
        final double t = progress();
        final List<Car> cars = new ArrayList<>(current.size());
        current.forEach((key, now) -> {
            final double[] points = blend(previous.get(key), now, t);
            cars.add(new Car(points, Boolean.TRUE.equals(powered.get(key)), Long.parseLong(key.substring(0, key.indexOf(':')))));
        });
        return cars;
    }

    public static Map<String, Double> parts(long id, int car) {
        return parts.getOrDefault(id + ":" + car, Map.of());
    }

    public static void applyLocalPart(long id, int car, int totalCars, String name, double value) {
        final Map<String, Map<String, Double>> copy = new HashMap<>(parts);
        for (int i = 0; i < totalCars; i++) {
            if (car < 0 || car == i) {
                final String key = id + ":" + i;
                final Map<String, Double> carMap = new HashMap<>(copy.getOrDefault(key, Map.of()));
                cn.jstxjf_.rte.consist.PartRules.apply(carMap, name, value);
                copy.put(key, carMap);
            }
        }
        parts = copy;
    }

    public static boolean powered(long id, int car) {
        return Boolean.TRUE.equals(powered.get(id + ":" + car));
    }

    public static View view(long id) {
        return System.currentTimeMillis() - updatedAt > STALE_MILLIS ? null : views.get(id);
    }

    public static String dimension() {
        return dimension;
    }

    public static java.util.Collection<View> views() {
        return System.currentTimeMillis() - updatedAt > STALE_MILLIS ? List.of() : views.values();
    }

    public static Definition definition(long id, int index) {
        return definitions.get(id + ":" + index);
    }

    public static long[] source(long id, int index) {
        return sources.get(id + ":" + index);
    }

    public static double[] bogiePoints(long id, int index) {
        final String key = id + ":" + index;
        final double[] now = currentBogies.get(key);
        if (now == null) {
            return null;
        }
        return blend(previousBogies.get(key), now, progress());
    }

    public static double[] carPoints(long id, int index) {
        final String key = id + ":" + index;
        final double[] now = current.get(key);
        if (now == null) {
            return null;
        }
        return blend(previous.get(key), now, progress());
    }

    public record Definition(String type, double length, double width, double bogie1, double bogie2, double padding1, double padding2) {
    }

    public record Car(double[] points, boolean powered, long consistId) {
    }

    private static double number(JsonObject json, String key) {
        return json.has(key) ? json.get(key).getAsDouble() : Double.NaN;
    }

    public record View(long id, double speed, int direction, int cars, List<String> branches, int selected, double junctionDistance, double limitKph,
                       double nextLimitKph, double nextLimitDistance, String platform, double platformDistance, double gradePermille,
                       double appliedPower, double appliedBrake, boolean driven, double massKg, double tractionN, double brakeN) {
    }
}
