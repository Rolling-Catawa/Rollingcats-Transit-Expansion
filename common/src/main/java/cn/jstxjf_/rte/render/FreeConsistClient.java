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

    private FreeConsistClient() {
    }

    public static void update(String dimensionKey, String json) {
        final Map<String, double[]> cars = new HashMap<>();
        final Map<String, Boolean> poweredCars = new HashMap<>();
        try {
            for (final JsonElement element : JsonParser.parseString(json).getAsJsonArray()) {
                final JsonObject consist = element.getAsJsonObject();
                final long id = consist.get("id").getAsLong();
                final JsonArray list = consist.getAsJsonArray("cars");
                for (int i = 0; i < list.size(); i++) {
                    final JsonObject car = list.get(i).getAsJsonObject();
                    final JsonArray xyz = car.getAsJsonArray("xyz");
                    final double[] points = new double[6];
                    for (int j = 0; j < 6; j++) {
                        points[j] = xyz.get(j).getAsDouble();
                    }
                    final String key = id + ":" + i;
                    cars.put(key, points);
                    poweredCars.put(key, car.get("p").getAsBoolean());
                }
            }
        } catch (RuntimeException e) {
            return;
        }
        previous = dimensionKey.equals(dimension) ? current : cars;
        current = cars;
        powered = poweredCars;
        dimension = dimensionKey;
        updatedAt = System.currentTimeMillis();
    }

    public static List<Car> cars(String dimensionKey) {
        final long age = System.currentTimeMillis() - updatedAt;
        if (!dimensionKey.equals(dimension) || age > STALE_MILLIS) {
            return List.of();
        }
        final double t = Math.min(1, age / (double) FRAME_MILLIS);
        final List<Car> cars = new ArrayList<>(current.size());
        current.forEach((key, now) -> {
            final double[] before = previous.getOrDefault(key, now);
            final double[] points = new double[6];
            for (int i = 0; i < 6; i++) {
                points[i] = before[i] + (now[i] - before[i]) * t;
            }
            cars.add(new Car(points, Boolean.TRUE.equals(powered.get(key))));
        });
        return cars;
    }

    public record Car(double[] points, boolean powered) {
    }
}
