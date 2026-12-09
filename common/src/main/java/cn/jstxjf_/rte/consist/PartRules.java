package cn.jstxjf_.rte.consist;

import java.util.Map;
import java.util.regex.Pattern;

public final class PartRules {

    public static final int MAX_PARTS = 64;
    public static final double MAX_VALUE = 1000;
    public static final String DOOR_LEFT = "door_left";
    public static final String DOOR_RIGHT = "door_right";
    public static final String HEADLIGHT = "headlight";
    public static final String PANTOGRAPH = "pantograph";
    public static final String HORN = "horn";

    private static final Pattern NAME = Pattern.compile("[a-z0-9_.]{1,32}");

    private PartRules() {
    }

    public static boolean validName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    public static boolean validValue(double value) {
        return Double.isFinite(value) && value >= 0 && value <= MAX_VALUE;
    }

    public static boolean apply(Map<String, Double> parts, String name, double value) {
        if (parts == null || !validName(name) || !validValue(value)) {
            return false;
        }
        if (!parts.containsKey(name) && parts.size() >= MAX_PARTS) {
            return false;
        }
        parts.put(name, value);
        return true;
    }

    public static double value(Map<String, Double> parts, String name) {
        final Double stored = parts == null ? null : parts.get(name);
        return stored != null ? stored : defaultValue(name);
    }

    public static double defaultValue(String name) {
        return HEADLIGHT.equals(name) || PANTOGRAPH.equals(name) ? 1 : 0;
    }
}
