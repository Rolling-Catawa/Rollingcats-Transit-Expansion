import cn.jstxjf_.rte.consist.PartRules;
import cn.jstxjf_.rte.consist.VehicleParts;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class VehiclePartsTest {

    private static int failures;

    public static void main(String[] args) {
        VehicleParts.reset();
        parsesAllFourKindsAndRejectsInvalid();
        resolvesVariationsAndRuntimeParts();
        stepsAndValuesCycleCleanly();
        if (failures > 0) {
            System.out.println("VehiclePartsTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("VehiclePartsTest OK");
    }

    private static void parsesAllFourKindsAndRejectsInvalid() {
        final VehicleParts.Spec toggle = VehicleParts.parseSpec("sunblind", "toggle", 2, 1.0, "遮阳帘", "");
        check("toggle parsed", toggle != null && toggle.kind() == VehicleParts.Kind.TOGGLE && toggle.defaultValue() == 1);
        final VehicleParts.Spec steps = VehicleParts.parseSpec("wiper", "steps", 3, 2.0, "雨刷", "");
        check("steps parsed", steps != null && steps.kind() == VehicleParts.Kind.STEPS && steps.steps() == 3 && steps.defaultValue() == 2);
        final VehicleParts.Spec value = VehicleParts.parseSpec("cab_light", "value", 1, 0.5, "", "");
        check("value parsed", value != null && value.kind() == VehicleParts.Kind.VALUE && value.defaultValue() == 0.5);
        final VehicleParts.Spec trigger = VehicleParts.parseSpec("bell", "trigger", 1, null, "", "rte:bell");
        check("trigger parsed", trigger != null && trigger.kind() == VehicleParts.Kind.TRIGGER && "rte:bell".equals(trigger.sound()));
        check("default horn is the RTE horn", "rte:horn".equals(VehicleParts.DEFAULT_HORN_SOUND));
        final VehicleParts.Spec horn = VehicleParts.parseSpec("horn", "trigger", 1, null, "", "");
        check("a horn without a sound uses the RTE horn", horn != null && "rte:horn".equals(horn.sound()));
        check("bad steps rejected", VehicleParts.parseSpec("bad", "steps", 1, 0.0, "", "") == null);
        check("bad type rejected", VehicleParts.parseSpec("bad", "slider", 2, 0.0, "", "") == null);
        check("bad name rejected", VehicleParts.parseSpec("Bad Name", "toggle", 2, 0.0, "", "") == null);
    }

    private static void resolvesVariationsAndRuntimeParts() {
        VehicleParts.reset();
        final VehicleParts.Spec wiper = VehicleParts.parseSpec("wiper", "steps", 3, 1.0, "Wiper", "");
        VehicleParts.register("my_emu", List.of(wiper));
        final List<VehicleParts.Spec> controls = VehicleParts.controlsFor(List.of("mtr_custom_train_my_emu_cab_1"), List.of("step_board"));
        check("builtins + declared + runtime", controls.size() == 7);
        check("declared wiper default used", VehicleParts.valueOf("mtr_custom_train_my_emu_trailer", Map.of(), "wiper") == 1.0);
        final Map<String, Double> stored = new HashMap<>();
        stored.put("wiper", 2.0);
        check("stored overrides declared default", VehicleParts.valueOf("mtr_custom_train_my_emu_cab_1", stored, "wiper") == 2.0);
        check("builtin headlight still defaults to 1", VehicleParts.valueOf("mtr_custom_train_my_emu_cab_1", Map.of(), PartRules.HEADLIGHT) == 1.0);
    }

    private static void stepsAndValuesCycleCleanly() {
        final VehicleParts.Spec steps = VehicleParts.parseSpec("wiper", "steps", 3, 0.0, "", "");
        check("step forward wraps", VehicleParts.nextValue(steps, 2, 1) == 0);
        check("step backward wraps", VehicleParts.nextValue(steps, 0, -1) == 2);
        final VehicleParts.Spec val = VehicleParts.parseSpec("cab_light", "value", 1, 0.4, "", "");
        check("value increments", Math.abs(VehicleParts.nextValue(val, 0.4, 1) - 0.6) < 1e-6);
        check("value clamps at 1", VehicleParts.nextValue(val, 0.9, 1) == 1.0);
        check("value clamps at 0", VehicleParts.nextValue(val, 0.1, -1) == 0.0);
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
