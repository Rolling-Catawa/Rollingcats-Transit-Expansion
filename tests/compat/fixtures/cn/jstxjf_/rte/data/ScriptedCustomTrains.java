package cn.jstxjf_.rte.data;

import java.util.HashMap;
import java.util.Map;

public final class ScriptedCustomTrains {
    public static final Map<String, Object> scripts = new HashMap<>();

    public static Object getScript(String id) {
        return scripts.get(id);
    }
}
