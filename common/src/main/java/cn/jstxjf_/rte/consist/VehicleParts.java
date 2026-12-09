package cn.jstxjf_.rte.consist;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class VehicleParts {

    public enum Kind {
        TOGGLE,
        STEPS,
        VALUE,
        TRIGGER
    }

    public record Spec(String name, Kind kind, int steps, double defaultValue, String label, String sound) {
    }

    public static final String DEFAULT_HORN_SOUND = "minecraft:item.goat_horn.sound.0";
    private static final String CUSTOM_PREFIX = "mtr_custom_train_";
    private static final String[] VARIATION_SUFFIXES = {"_trailer", "_cab_1", "_cab_2", "_cab_3"};
    private static final List<Spec> BUILTINS = List.of(
        new Spec(PartRules.DOOR_LEFT, Kind.TOGGLE, 2, 0, "", ""),
        new Spec(PartRules.DOOR_RIGHT, Kind.TOGGLE, 2, 0, "", ""),
        new Spec(PartRules.HEADLIGHT, Kind.TOGGLE, 2, 1, "", ""),
        new Spec(PartRules.PANTOGRAPH, Kind.TOGGLE, 2, 1, "", ""),
        new Spec(PartRules.HORN, Kind.TRIGGER, 1, 0, "", DEFAULT_HORN_SOUND)
    );
    private static final Map<String, List<Spec>> REGISTRY = new ConcurrentHashMap<>();

    private VehicleParts() {
    }

    public static void reset() {
        REGISTRY.clear();
    }

    public static Spec parseSpec(String name, String type, int steps, Double defaultVal, String label, String sound) {
        if (!PartRules.validName(name) || type == null) {
            return null;
        }
        final Kind kind = switch (type.trim().toLowerCase(Locale.ROOT)) {
            case "toggle" -> Kind.TOGGLE;
            case "steps" -> Kind.STEPS;
            case "value" -> Kind.VALUE;
            case "trigger" -> Kind.TRIGGER;
            default -> null;
        };
        if (kind == null) {
            return null;
        }
        final int cleanSteps = kind == Kind.STEPS ? Math.max(2, Math.min((int) PartRules.MAX_VALUE + 1, steps)) : (kind == Kind.TOGGLE ? 2 : 1);
        if (kind == Kind.STEPS && steps < 2) {
            return null;
        }
        final double fallback = PartRules.defaultValue(name);
        final double rawDefault = defaultVal != null && Double.isFinite(defaultVal) ? defaultVal : fallback;
        final double cleanDefault = switch (kind) {
            case TOGGLE -> rawDefault >= 0.5 ? 1 : 0;
            case STEPS -> Math.max(0, Math.min(cleanSteps - 1, Math.round(rawDefault)));
            case VALUE -> Math.max(0, Math.min(1, rawDefault));
            case TRIGGER -> 0;
        };
        final String cleanLabel = label == null ? "" : label.trim();
        final String defaultSound = PartRules.HORN.equals(name) ? DEFAULT_HORN_SOUND : "";
        final String cleanSound = sound == null || sound.trim().isEmpty() ? defaultSound : sound.trim();
        return new Spec(name, kind, cleanSteps, cleanDefault, cleanLabel, cleanSound);
    }

    public static void register(String vehicleId, List<Spec> specs) {
        if (vehicleId == null || vehicleId.isBlank() || specs == null || specs.isEmpty()) {
            return;
        }
        final List<Spec> copy = List.copyOf(specs);
        final String normalized = normalizeId(vehicleId);
        REGISTRY.put(vehicleId.trim().toLowerCase(Locale.ROOT), copy);
        if (!normalized.isEmpty()) {
            REGISTRY.put(normalized, copy);
        }
    }

    public static List<Spec> declaredFor(String vehicleType) {
        if (vehicleType == null || vehicleType.isEmpty()) {
            return List.of();
        }
        final String lower = vehicleType.toLowerCase(Locale.ROOT);
        final List<Spec> direct = REGISTRY.get(lower);
        if (direct != null) {
            return direct;
        }
        final List<Spec> normalized = REGISTRY.get(normalizeId(lower));
        return normalized != null ? normalized : List.of();
    }

    public static List<Spec> controlsFor(Collection<String> vehicleTypes, Collection<String> runtimeKeys) {
        final Map<String, Spec> merged = new LinkedHashMap<>();
        for (final Spec builtin : BUILTINS) {
            merged.put(builtin.name(), builtin);
        }
        if (vehicleTypes != null) {
            for (final String type : vehicleTypes) {
                for (final Spec spec : declaredFor(type)) {
                    merged.put(spec.name(), spec);
                }
            }
        }
        if (runtimeKeys != null) {
            for (final String key : runtimeKeys) {
                if (PartRules.validName(key) && !merged.containsKey(key)) {
                    merged.put(key, new Spec(key, Kind.TOGGLE, 2, PartRules.defaultValue(key), "", ""));
                }
            }
        }
        return new ArrayList<>(merged.values());
    }

    public static double valueOf(String vehicleType, Map<String, Double> parts, String name) {
        if (parts != null) {
            final Double stored = parts.get(name);
            if (stored != null) {
                return stored;
            }
        }
        for (final Spec spec : declaredFor(vehicleType)) {
            if (spec.name().equals(name)) {
                return spec.defaultValue();
            }
        }
        return PartRules.defaultValue(name);
    }

    public static double nextValue(Spec spec, double current, int direction) {
        if (spec == null) {
            return current >= 0.5 ? 0 : 1;
        }
        return switch (spec.kind()) {
            case TOGGLE -> current >= 0.5 ? 0 : 1;
            case STEPS -> Math.floorMod((int) Math.round(current) + (direction >= 0 ? 1 : -1), Math.max(2, spec.steps()));
            case VALUE -> Math.round(Math.max(0, Math.min(1, current + (direction >= 0 ? 0.2 : -0.2))) * 100.0) / 100.0;
            case TRIGGER -> 1;
        };
    }

    public static String normalizeId(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (value.startsWith(CUSTOM_PREFIX)) {
            value = value.substring(CUSTOM_PREFIX.length());
        }
        for (final String suffix : VARIATION_SUFFIXES) {
            if (value.endsWith(suffix) && value.length() > suffix.length()) {
                value = value.substring(0, value.length() - suffix.length());
                break;
            }
        }
        return value;
    }
}
