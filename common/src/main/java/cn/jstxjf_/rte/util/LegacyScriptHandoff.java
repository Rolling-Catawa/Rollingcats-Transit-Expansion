package cn.jstxjf_.rte.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;

public final class LegacyScriptHandoff {

    private static final String[] INLINE_SCRIPT_KEYS = {"script_files", "script_texts", "script_input"};

    private LegacyScriptHandoff() {
    }

    public static int stripInlineScripts(JsonObject root) {
        if (root == null) {
            return 0;
        }
        final JsonElement customTrains = root.get("custom_trains");
        if (customTrains == null || !customTrains.isJsonObject()) {
            return 0;
        }
        int handedOff = 0;
        for (final Map.Entry<String, JsonElement> entry : customTrains.getAsJsonObject().entrySet()) {
            final JsonElement value = entry.getValue();
            if (value == null || !value.isJsonObject()) {
                continue;
            }
            final JsonObject train = value.getAsJsonObject();
            if (train.has("script_id")) {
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
