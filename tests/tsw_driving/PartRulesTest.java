import cn.jstxjf_.rte.consist.PartRules;

import java.util.HashMap;
import java.util.Map;

public final class PartRulesTest {

    private static int failures;

    public static void main(String[] args) {
        namesFollowTheDeclaredPattern();
        valuesMustBeFiniteAndInRange();
        applyRespectsThePartLimit();
        builtInPartsHaveDefaults();
        if (failures > 0) {
            System.out.println("PartRulesTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("PartRulesTest OK");
    }

    private static void namesFollowTheDeclaredPattern() {
        check("simple name", PartRules.validName("pantograph"));
        check("dots digits underscores", PartRules.validName("cab.light_2"));
        check("upper case rejected", !PartRules.validName("Pantograph"));
        check("space rejected", !PartRules.validName("door left"));
        check("empty rejected", !PartRules.validName(""));
        check("null rejected", !PartRules.validName(null));
        check("32 chars accepted", PartRules.validName("a".repeat(32)));
        check("33 chars rejected", !PartRules.validName("a".repeat(33)));
    }

    private static void valuesMustBeFiniteAndInRange() {
        check("zero", PartRules.validValue(0));
        check("thousand", PartRules.validValue(1000));
        check("negative rejected", !PartRules.validValue(-0.5));
        check("too large rejected", !PartRules.validValue(1000.5));
        check("nan rejected", !PartRules.validValue(Double.NaN));
        check("infinity rejected", !PartRules.validValue(Double.POSITIVE_INFINITY));
    }

    private static void applyRespectsThePartLimit() {
        final Map<String, Double> parts = new HashMap<>();
        for (int i = 0; i < PartRules.MAX_PARTS; i++) {
            check("fill " + i, PartRules.apply(parts, "p" + i, 1));
        }
        check("65th part rejected", !PartRules.apply(parts, "extra", 1));
        check("existing part still updates", PartRules.apply(parts, "p3", 0.5) && parts.get("p3") == 0.5);
        check("invalid name rejected", !PartRules.apply(new HashMap<>(), "Bad Name", 1));
        check("invalid value rejected", !PartRules.apply(new HashMap<>(), "ok", Double.NaN));
    }

    private static void builtInPartsHaveDefaults() {
        final Map<String, Double> parts = new HashMap<>();
        check("doors default closed", PartRules.value(parts, PartRules.DOOR_LEFT) == 0 && PartRules.value(parts, PartRules.DOOR_RIGHT) == 0);
        check("headlight default on", PartRules.value(parts, PartRules.HEADLIGHT) == 1);
        check("pantograph default up", PartRules.value(parts, PartRules.PANTOGRAPH) == 1);
        check("unknown default zero", PartRules.value(parts, "wiper") == 0);
        parts.put(PartRules.HEADLIGHT, 0.0);
        check("stored value wins", PartRules.value(parts, PartRules.HEADLIGHT) == 0);
        check("null map uses defaults", PartRules.value(null, PartRules.PANTOGRAPH) == 1);
    }

    private static void check(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
