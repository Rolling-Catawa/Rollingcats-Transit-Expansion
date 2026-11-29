package cn.jstxjf_.rte.util;

import com.google.gson.JsonObject;

public final class LegacyScriptBody {

    private LegacyScriptBody() {
    }

    public static String bodyJson(String sizeSpec) {
        if (sizeSpec == null) {
            return null;
        }
        final String[] size = sizeSpec.split("_");
        if (size.length != 2) {
            return null;
        }
        try {
            final JsonObject body = new JsonObject();
            body.addProperty("transport_mode", "TRAIN");
            body.addProperty("length", Double.parseDouble(size[0]));
            body.addProperty("width", Double.parseDouble(size[1]));
            body.addProperty("door_max", 0);
            return body.toString();
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
