import cn.jstxjf_.rte.util.LegacyScriptHandoff;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.Set;

public final class LegacyScriptHandoffTest {

    private static int failures;

    public static void main(String[] args) {
        stripsInlineScriptsFromLegacyTrains();
        keepsTrainsThatReferenceAScriptId();
        preservesSharedDefinitionsInEitherOrder();
        respectsOtherPacksAndReloads();
        ignoresInvalidReferences();
        leavesModernResourcesAlone();
        toleratesMalformedEntries();
        reportsHowManyTrainsWereHandedOff();
        if (failures > 0) {
            System.out.println("LegacyScriptHandoffTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("LegacyScriptHandoffTest OK");
    }

    private static JsonObject parse(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    private static void stripsInlineScriptsFromLegacyTrains() {
        final JsonObject root = parse("{\"custom_trains\":{\"gz_a1\":{\"name\":\"A1\",\"script_files\":[\"a.js\"],\"script_texts\":[\"x\"],\"script_input\":{}}}}");
        LegacyScriptHandoff.stripInlineScripts(root);
        final JsonObject train = root.getAsJsonObject("custom_trains").getAsJsonObject("gz_a1");
        check("script_files removed", !train.has("script_files"));
        check("script_texts removed", !train.has("script_texts"));
        check("script_input removed", !train.has("script_input"));
        check("other fields kept", train.has("name"));
    }

    private static void keepsTrainsThatReferenceAScriptId() {
        final JsonObject root = parse("{\"custom_trains\":{\"t\":{\"script_id\":\"s\",\"script_files\":[\"a.js\"]}}}");
        LegacyScriptHandoff.stripInlineScripts(root);
        check("script_id train untouched", root.getAsJsonObject("custom_trains").getAsJsonObject("t").has("script_files"));
    }

    private static void preservesSharedDefinitionsInEitherOrder() {
        final String source = "\"lcd\":{\"script_files\":[\"a.js\"],\"script_input\":{\"a\":1}}";
        final String target = "\"alias\":{\"script_id\":\"mtr_custom_train_lcd\"}";
        for (String pair : new String[]{source + "," + target, target + "," + source}) {
            final JsonObject root = parse("{\"custom_trains\":{" + pair + ",\"plain\":{\"script_texts\":[\"x\"]}}}");
            final JsonObject trains = root.getAsJsonObject("custom_trains");
            final JsonObject before = trains.getAsJsonObject("lcd").deepCopy();
            check("only unshared train handed off", LegacyScriptHandoff.stripInlineScripts(root) == 1);
            check("shared script and input preserved", before.equals(trains.get("lcd")));
            check("handoff is idempotent", LegacyScriptHandoff.stripInlineScripts(root) == 0);
        }
    }

    private static void respectsOtherPacksAndReloads() {
        final JsonObject links = parse("{\"vehicles\":[{\"scriptId\":\"mtr_custom_train_new\"}],\"custom_trains\":{\"ref\":{\"script_id\":\"mtr_custom_train_old\"}}}");
        final Set<String> shared = LegacyScriptHandoff.references(links);
        check("legacy and modern references indexed", shared.equals(Set.of("mtr_custom_train_new", "mtr_custom_train_old")));
        final JsonObject source = parse("{\"custom_trains\":{\"old\":{\"script_files\":[\"x.js\"]},\"new\":{\"script_texts\":[\"y\"]}}}");
        check("cross-pack shared scripts kept", LegacyScriptHandoff.stripInlineScripts(source, shared) == 0);
        check("unrelated named script does not claim a train", LegacyScriptHandoff.stripInlineScripts(source.deepCopy(), Set.of("old", "new")) == 2);
        check("removed references no longer retained", LegacyScriptHandoff.stripInlineScripts(source, Set.of()) == 2);
    }

    private static void ignoresInvalidReferences() {
        final JsonObject root = parse("{\"custom_trains\":{\"a\":{\"script_id\":{}},\"b\":{\"script_id\":null}},\"vehicles\":[null,1,{\"scriptId\":[]},{\"scriptId\":\" \"}]}");
        check("malformed references ignored", LegacyScriptHandoff.references(root).isEmpty());
    }

    private static void leavesModernResourcesAlone() {
        final JsonObject root = parse("{\"vehicles\":[{\"id\":\"v\",\"scriptId\":\"s\"}],\"vehicleScripts\":[{\"id\":\"s\",\"scriptLocations\":[\"a.js\"]}]}");
        final String before = root.toString();
        LegacyScriptHandoff.stripInlineScripts(root);
        check("modern resources unchanged", before.equals(root.toString()));
    }

    private static void toleratesMalformedEntries() {
        final JsonObject root = parse("{\"custom_trains\":{\"a\":1,\"b\":null,\"c\":[1]}}");
        LegacyScriptHandoff.stripInlineScripts(root);
        final JsonObject list = parse("{\"custom_trains\":[1,2]}");
        LegacyScriptHandoff.stripInlineScripts(list);
        LegacyScriptHandoff.stripInlineScripts(null);
        check("malformed input survives", true);
    }

    private static void reportsHowManyTrainsWereHandedOff() {
        final JsonObject root = parse("{\"custom_trains\":{\"a\":{\"script_files\":[\"a.js\"]},\"b\":{\"name\":\"no script\"},\"c\":{\"script_texts\":[\"x\"]}}}");
        check("two trains handed off", LegacyScriptHandoff.stripInlineScripts(root) == 2);
    }

    private static void check(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
