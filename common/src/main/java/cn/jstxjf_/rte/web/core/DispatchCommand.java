package cn.jstxjf_.rte.web.core;

import org.mtr.libraries.com.google.gson.JsonElement;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.mtr.libraries.com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public record DispatchCommand(Action action, String dimension, String target, double value, List<String> stops, String label, boolean fromPlatform) {

    public static final double MIN_SPEED_KPH = 5;
    public static final double MAX_SPEED_KPH = 400;
    public static final int MIN_DELAY_SECONDS = 5;
    public static final int MAX_DELAY_SECONDS = 3600;
    public static final int MAX_STOPS = 32;
    public static final int MAX_LABEL_LENGTH = 40;
    private static final Pattern VEHICLE_ID = Pattern.compile("[0-9a-fA-F]{1,16}");
    private static final Pattern RAIL_ID = Pattern.compile("[0-9A-Za-z_:.\\-]{1,160}");
    private static final Pattern SWITCH_NODE = Pattern.compile("-?[0-9]{1,8},-?[0-9]{1,4},-?[0-9]{1,8}");
    private static final Pattern DIMENSION = Pattern.compile("[a-z0-9_.\\-]+:[a-z0-9_./\\-]+");

    public enum Scope {VEHICLE, DEPOT, RAIL, WORLD, SIDING, ROUTE, SWITCH}

    public enum Action {
        HOLD(Scope.VEHICLE, false, false),
        RELEASE(Scope.VEHICLE, false, false),
        DELAY(Scope.VEHICLE, true, false),
        SKIP(Scope.VEHICLE, false, false),
        CANCEL_SKIP(Scope.VEHICLE, false, false),
        SPEED_LIMIT(Scope.VEHICLE, true, false),
        CLEAR_SPEED_LIMIT(Scope.VEHICLE, false, false),
        STOP(Scope.VEHICLE, false, true),
        RESUME(Scope.VEHICLE, false, false),
        RETURN_DEPOT(Scope.VEHICLE, false, true),
        DEPOT_GENERATE(Scope.DEPOT, false, false),
        DEPOT_DEPLOY(Scope.DEPOT, false, true),
        DEPOT_CLEAR(Scope.DEPOT, false, true),
        SECTION_LIMIT(Scope.RAIL, true, false),
        CLEAR_SECTION_LIMIT(Scope.RAIL, false, false),
        BLOCK(Scope.RAIL, false, true),
        UNBLOCK(Scope.RAIL, false, false),
        SET_TIME(Scope.WORLD, true, true),
        PLAN_TRIP(Scope.SIDING, false, false),
        CUSTOM_TRIP(Scope.SIDING, false, true),
        ROUTE_PRIORITY(Scope.ROUTE, true, false),
        THROW_SWITCH(Scope.SWITCH, false, false);

        public final Scope scope;
        public final boolean needsValue;
        public final boolean dangerous;

        Action(Scope scope, boolean needsValue, boolean dangerous) {
            this.scope = scope;
            this.needsValue = needsValue;
            this.dangerous = dangerous;
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Action of(String key) {
            if (key == null) {
                return null;
            }
            for (final Action action : values()) {
                if (action.key().equals(key)) {
                    return action;
                }
            }
            return null;
        }
    }

    public static Result parse(String body) {
        final JsonObject root;
        try {
            final JsonElement element = JsonParser.parseString(body == null ? "" : body);
            if (!element.isJsonObject()) {
                return Result.error("bad_request");
            }
            root = element.getAsJsonObject();
        } catch (Exception e) {
            return Result.error("bad_request");
        }
        final Action action = Action.of(string(root, "action"));
        if (action == null) {
            return Result.error("unknown_action");
        }
        final String dimension = string(root, "dimension");
        if (action.scope != Scope.WORLD && (dimension == null || !DIMENSION.matcher(dimension).matches())) {
            return Result.error("bad_dimension");
        }
        final String target = string(root, "target");
        final Pattern pattern = switch (action.scope) {
            case VEHICLE, DEPOT, SIDING, ROUTE -> VEHICLE_ID;
            case RAIL -> RAIL_ID;
            case SWITCH -> SWITCH_NODE;
            case WORLD -> null;
        };
        if (pattern != null && (target == null || !pattern.matcher(target).matches())) {
            return Result.error("bad_target");
        }
        double value = 0;
        if (action.needsValue) {
            if (!root.has("value") || !root.get("value").isJsonPrimitive() || !root.get("value").getAsJsonPrimitive().isNumber()) {
                return Result.error("bad_value");
            }
            value = root.get("value").getAsDouble();
            if (!Double.isFinite(value) || !valueInRange(action, value)) {
                return Result.error("bad_value");
            }
        }
        if (action.dangerous && !(root.has("confirm") && root.get("confirm").isJsonPrimitive() && root.get("confirm").getAsJsonPrimitive().isBoolean()
            && root.get("confirm").getAsBoolean())) {
            return Result.error("confirm_required");
        }
        final List<String> stops = new ArrayList<>();
        String label = "";
        boolean fromPlatform = false;
        if (action.scope == Scope.SIDING) {
            if (!root.has("stops") || !root.get("stops").isJsonArray()) {
                return Result.error("bad_stops");
            }
            for (final JsonElement element : root.getAsJsonArray("stops")) {
                if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString() || !VEHICLE_ID.matcher(element.getAsString()).matches()) {
                    return Result.error("bad_stops");
                }
                stops.add(element.getAsString().toLowerCase(Locale.ROOT));
            }
            if (stops.isEmpty() || stops.size() > MAX_STOPS) {
                return Result.error("bad_stops");
            }
            for (int i = 1; i < stops.size(); i++) {
                if (stops.get(i).equals(stops.get(i - 1))) {
                    return Result.error("bad_stops");
                }
            }
            final String mode = string(root, "mode");
            if (mode != null && !mode.equals("siding") && !mode.equals("platform")) {
                return Result.error("bad_mode");
            }
            fromPlatform = "platform".equals(mode);
            if (fromPlatform && stops.size() < 2) {
                return Result.error("bad_stops");
            }
            final String rawLabel = string(root, "label");
            if (rawLabel != null) {
                label = rawLabel.replaceAll("\\p{Cntrl}", "").trim();
                if (label.length() > MAX_LABEL_LENGTH) {
                    label = label.substring(0, MAX_LABEL_LENGTH);
                }
            }
        }
        final String normalizedTarget = target == null ? "" : (pattern == VEHICLE_ID ? target.toLowerCase(Locale.ROOT) : target);
        return new Result(new DispatchCommand(action, dimension == null ? "" : dimension, normalizedTarget, value, List.copyOf(stops), label, fromPlatform), null);
    }

    public static boolean valueInRange(Action action, double value) {
        return switch (action) {
            case SPEED_LIMIT, SECTION_LIMIT -> value >= MIN_SPEED_KPH && value <= MAX_SPEED_KPH;
            case DELAY -> value >= MIN_DELAY_SECONDS && value <= MAX_DELAY_SECONDS;
            case SET_TIME -> value >= 0 && value < 24;
            case ROUTE_PRIORITY -> value >= 0 && value <= 9 && value == Math.rint(value);
            default -> true;
        };
    }

    public static long dayTimeTicks(double hour) {
        return Math.floorMod(Math.round((hour - 6) * 1000), 24000);
    }

    public long vehicleId() {
        return Long.parseUnsignedLong(target, 16);
    }

    public String detail() {
        if (action == Action.CUSTOM_TRIP) {
            return (label.isEmpty() ? "" : label + " ") + String.join(">", stops);
        }
        return action.needsValue ? formatValue(value) : "";
    }

    public List<Long> stopIds() {
        final List<Long> ids = new ArrayList<>();
        for (final String stop : stops) {
            ids.add(Long.parseUnsignedLong(stop, 16));
        }
        return ids;
    }

    private static String formatValue(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    private static String string(JsonObject root, String key) {
        if (!root.has(key) || !root.get(key).isJsonPrimitive() || !root.get(key).getAsJsonPrimitive().isString()) {
            return null;
        }
        return root.get(key).getAsString();
    }

    public long[] switchNode() {
        final String[] parts = target.split(",");
        return new long[]{Long.parseLong(parts[0]), Long.parseLong(parts[1]), Long.parseLong(parts[2])};
    }

    public record Result(DispatchCommand command, String error) {

        static Result error(String error) {
            return new Result(null, error);
        }

        public boolean ok() {
            return command != null;
        }
    }
}
