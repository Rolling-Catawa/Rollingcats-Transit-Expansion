package cn.jstxjf_.rte.web.core;

import org.mtr.libraries.com.google.gson.JsonArray;
import org.mtr.libraries.com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.function.ToIntFunction;

public final class TrainFrames {

    public static final int MAX_TRAINS = 500;

    private TrainFrames() {
    }

    public static List<TrainSnapshot.Train> select(TrainSnapshot snapshot, BoundingBox box, int limit) {
        final List<TrainSnapshot.Train> inside = new ArrayList<>();
        for (final TrainSnapshot.Train train : snapshot.trains()) {
            for (final TrainSnapshot.Car car : train.cars()) {
                if (box.intersects(car.x(), car.z(), car.x(), car.z())) {
                    inside.add(train);
                    break;
                }
            }
        }
        if (inside.size() > limit) {
            final double centerX = (box.minX() + box.maxX()) / 2;
            final double centerZ = (box.minZ() + box.maxZ()) / 2;
            inside.sort(Comparator.comparingDouble(train -> {
                final TrainSnapshot.Car head = train.cars().get(0);
                return Math.hypot(head.x() - centerX, head.z() - centerZ);
            }));
            return List.copyOf(inside.subList(0, limit));
        }
        return inside;
    }

    public static String metaKey(TrainSnapshot.Train train) {
        final List<Object> cars = new ArrayList<>();
        for (final TrainSnapshot.Car car : train.cars()) {
            cars.add(car.vehicleId());
            cars.add(car.length());
            cars.add(car.width());
        }
        return train.id() + "|" + Objects.hash(train.routeId(), train.color(), train.routeName(), train.destination(), train.nextStation(), train.mode(), cars,
            train.depotId(), Double.isNaN(train.limitKph()) ? -1 : Math.round(train.limitKph()));
    }

    public static String meta(List<TrainSnapshot.Train> trains, Map<String, String> sentKeys, ToIntFunction<String> index) {
        final JsonArray items = new JsonArray();
        for (final TrainSnapshot.Train train : trains) {
            final String key = metaKey(train);
            if (key.equals(sentKeys.put(train.id(), key))) {
                continue;
            }
            final JsonObject item = new JsonObject();
            item.addProperty("n", index.applyAsInt(train.id()));
            item.addProperty("id", train.id());
            item.addProperty("route", train.routeId());
            item.addProperty("color", train.color());
            item.addProperty("name", train.routeName());
            item.addProperty("dest", train.destination());
            item.addProperty("next", train.nextStation());
            item.addProperty("mode", train.mode());
            item.addProperty("depot", train.depotId());
            if (!Double.isNaN(train.limitKph())) {
                item.addProperty("limit", Math.round(train.limitKph()));
            }
            final JsonArray cars = new JsonArray();
            for (final TrainSnapshot.Car car : train.cars()) {
                final JsonArray entry = new JsonArray();
                entry.add(car.vehicleId());
                entry.add(car.length());
                entry.add(car.width());
                cars.add(entry);
            }
            item.add("cars", cars);
            items.add(item);
        }
        if (items.isEmpty()) {
            return "";
        }
        final JsonObject root = new JsonObject();
        root.add("trains", items);
        return root.toString();
    }

    public static String positions(List<TrainSnapshot.Train> trains, long timeMillis, ToIntFunction<String> index) {
        final StringBuilder builder = new StringBuilder(trains.size() * 64 + 32);
        builder.append("{\"t\":").append(timeMillis).append(",\"v\":[");
        for (int i = 0; i < trains.size(); i++) {
            final TrainSnapshot.Train train = trains.get(i);
            if (i > 0) {
                builder.append(',');
            }
            builder.append('[').append(index.applyAsInt(train.id())).append(',')
                .append(Math.round(train.speedKph() * 10)).append(',')
                .append(train.status());
            for (final TrainSnapshot.Car car : train.cars()) {
                builder.append(',').append(Math.round(car.x() * 10))
                    .append(',').append(Math.round(car.z() * 10))
                    .append(',').append(Math.round(car.yaw() * 1000));
            }
            builder.append(']');
        }
        builder.append("],\"h\":[");
        for (int i = 0; i < trains.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            appendHeights(builder, trains.get(i).cars());
        }
        return builder.append("]}").toString();
    }

    private static void appendHeights(StringBuilder builder, List<TrainSnapshot.Car> cars) {
        final long first = cars.isEmpty() ? 0 : Math.round(cars.get(0).y() * 10);
        boolean level = true;
        for (final TrainSnapshot.Car car : cars) {
            level &= Math.round(car.y() * 10) == first;
        }
        if (level) {
            builder.append(first);
            return;
        }
        builder.append('[');
        for (int c = 0; c < cars.size(); c++) {
            if (c > 0) {
                builder.append(',');
            }
            builder.append(Math.round(cars.get(c).y() * 10));
        }
        builder.append(']');
    }
}
