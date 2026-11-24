package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.physics.Reverser;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ReverserStore {

    private static final Map<Long, Entry> ENTRIES = new ConcurrentHashMap<>();

    private ReverserStore() {
    }

    public static Reverser get(long vehicleId) {
        final Entry entry = ENTRIES.get(vehicleId);
        return entry == null ? Reverser.FORWARD : entry.state();
    }

    public static double reverseStart(long vehicleId, double fallback) {
        final Entry entry = ENTRIES.get(vehicleId);
        return entry == null ? fallback : entry.startProgress();
    }

    public static void set(long vehicleId, Reverser state, double startProgress) {
        if (state == Reverser.FORWARD) {
            ENTRIES.remove(vehicleId);
        } else {
            ENTRIES.put(vehicleId, new Entry(state, startProgress));
        }
    }

    public static String toJson() {
        final JsonObject json = new JsonObject();
        ENTRIES.forEach((id, entry) -> {
            final JsonObject value = new JsonObject();
            value.addProperty("state", entry.state().name());
            value.addProperty("start", entry.startProgress());
            json.add(Long.toString(id), value);
        });
        return json.toString();
    }

    public static void replaceAll(String text) {
        ENTRIES.clear();
        try {
            for (final Map.Entry<String, JsonElement> entry : JsonParser.parseString(text).getAsJsonObject().entrySet()) {
                final JsonObject value = entry.getValue().getAsJsonObject();
                set(Long.parseLong(entry.getKey()), Reverser.fromName(value.get("state").getAsString()), value.get("start").getAsDouble());
            }
        } catch (RuntimeException ignored) {
            ENTRIES.clear();
        }
    }

    private record Entry(Reverser state, double startProgress) {
    }
}
