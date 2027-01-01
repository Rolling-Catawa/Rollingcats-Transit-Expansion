package cn.jstxjf_.rte.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class LegacyScriptHandoff {

    private static final String[] INLINE_SCRIPT_KEYS = {"script_files", "script_texts", "script_input"};

    private LegacyScriptHandoff() {
    }

    public static Set<String> references(JsonObject root) {
        final Set<String> ids = new HashSet<>();
        final JsonElement legacy = root.get("custom_trains");
        if (legacy != null && legacy.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : legacy.getAsJsonObject().entrySet()) {
                collect(ids, entry.getValue(), "script_id");
            }
        }
        final JsonElement vehicles = root.get("vehicles");
        if (vehicles != null && vehicles.isJsonArray()) {
            for (JsonElement vehicle : vehicles.getAsJsonArray()) {
                collect(ids, vehicle, "scriptId");
            }
        }
        return ids;
    }

    private static void collect(Set<String> ids, JsonElement vehicle, String key) {
        if (vehicle == null || !vehicle.isJsonObject()) {
            return;
        }
        final JsonElement id = vehicle.getAsJsonObject().get(key);
        if (id != null && id.isJsonPrimitive() && !id.getAsString().isBlank()) {
            ids.add(id.getAsString());
        }
    }

    public static int stripInlineScripts(JsonObject root) {
        return stripInlineScripts(root, Set.of());
    }

    public static int stripInlineScripts(JsonObject root, Set<String> shared) {
        if (root == null) {
            return 0;
        }
        final JsonElement customTrains = root.get("custom_trains");
        if (customTrains == null || !customTrains.isJsonObject()) {
            return 0;
        }
        final Set<String> local = references(root);
        int handedOff = 0;
        for (final Map.Entry<String, JsonElement> entry : customTrains.getAsJsonObject().entrySet()) {
            final JsonElement value = entry.getValue();
            if (value == null || !value.isJsonObject()) {
                continue;
            }
            final JsonObject train = value.getAsJsonObject();
            final String scriptId = "mtr_custom_train_" + entry.getKey();
            if (train.has("script_id") || local.contains(scriptId) || shared.contains(scriptId)) {
                continue;
            }
            boolean removed = false;
            for (final String key : INLINE_SCRIPT_KEYS) {
                removed |= train.remove(key) != null;
            }
            if (removed) {
                handedOff++;
            }
        }
        return handedOff;
    }
}
