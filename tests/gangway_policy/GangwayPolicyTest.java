import cn.jstxjf_.rte.data.GangwayPolicy;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.List;

public final class GangwayPolicyTest {

    private static int failures;

    public static void main(String[] args) {
        lcdScriptNamedConnKeepsBuiltinGangway();
        scriptDrawingConnectionSuppressesBuiltinGangway();
        inlineScriptDrawingConnectionSuppressesBuiltinGangway();
        airConnectionIdIsRecorded();
        vehicleWithoutGangwayFieldsKeepsForcedGangway();
        explicitFalseDeclaresNoGangway();
        connectionOnlyContinuesFromTheAdjacentCar();
        cacheDoesNotRememberBeforePackRegistration();
        skippedModelGroupCannotBridgeTwoCars();
        if (failures > 0) {
            System.out.println("GangwayPolicyTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("GangwayPolicyTest OK");
    }

    private static JsonObject vehicle(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    private static void lcdScriptNamedConnKeepsBuiltinGangway() {
        GangwayPolicy.reset();
        GangwayPolicy.record("gzmtr_a8_lcd", vehicle("{\"base_train_type\":\"train_19_2\",\"script_files\":[\"mtr:a9lcd/a9lcd/conn_lcd_a9/conn_lcd_main_a8.js\"]}"));
        GangwayPolicy.recordScriptSources("gzmtr_a8_lcd", List.of("function render(ctx, state, train) { ctx.drawCarModel(lcd, 0, null); }"));
        checkTrue("gzmtr_a8_lcd keeps the builtin gangway", !GangwayPolicy.isSelfHandled("gzmtr_a8_lcd"));
    }

    private static void scriptDrawingConnectionSuppressesBuiltinGangway() {
        GangwayPolicy.reset();
        GangwayPolicy.record("pack_conn", vehicle("{\"base_train_type\":\"train_19_2\",\"script_files\":[\"mtr:pack/gangway.js\"]}"));
        GangwayPolicy.recordScriptSources("pack_conn", List.of("function render(ctx) { ctx.drawConnModel(model, 1, m); }"));
        checkTrue("script with drawConnModel is self handled", GangwayPolicy.isSelfHandled("pack_conn"));
        checkTrue("variation suffix resolves to the base id", GangwayPolicy.isSelfHandled("mtr_custom_train_pack_conn_trailer") || GangwayPolicy.isSelfHandled("pack_conn_trailer"));
    }

    private static void inlineScriptDrawingConnectionSuppressesBuiltinGangway() {
        GangwayPolicy.reset();
        GangwayPolicy.record("inline", vehicle("{\"base_train_type\":\"train_19_2\",\"script_texts\":[\"ctx.drawConnStretchTexture(t, 1);\"]}"));
        checkTrue("inline script with drawConnStretchTexture is self handled", GangwayPolicy.isSelfHandled("inline"));
    }

    private static void airConnectionIdIsRecorded() {
        GangwayPolicy.reset();
        GangwayPolicy.record("dldt1_0104_4m_js", vehicle("{\"base_train_type\":\"train_19_2\",\"gangway_connection_id\":\"mtr:entity/air\",\"script_files\":[\"mtr:dldt1/conn/conn_dldt1.js\"]}"));
        checkTrue("air connection id recorded", "mtr:entity/air".equals(GangwayPolicy.connectionIdOf("dldt1_0104_4m_js")));
        checkTrue("air connection does not count as no gangway", !GangwayPolicy.declaresNoGangway("dldt1_0104_4m_js"));
    }

    private static void vehicleWithoutGangwayFieldsKeepsForcedGangway() {
        GangwayPolicy.reset();
        GangwayPolicy.record("ds_1", vehicle("{\"name\":\"DS 1\",\"length\":19,\"width\":3}"));
        checkTrue("vehicle that leaves every gangway field out does not declare no gangway", !GangwayPolicy.declaresNoGangway("ds_1"));
    }

    private static void explicitFalseDeclaresNoGangway() {
        GangwayPolicy.reset();
        GangwayPolicy.record("bus", vehicle("{\"base_train_type\":\"train_19_2\",\"has_gangway_connection\":false}"));
        checkTrue("has_gangway_connection false declares no gangway", GangwayPolicy.declaresNoGangway("bus"));
    }

    private static void connectionOnlyContinuesFromTheAdjacentCar() {
        checkTrue("unused connection is not stale", !GangwayPolicy.isStaleConnection(GangwayPolicy.NO_CAR, 3));
        checkTrue("connection from the previous car continues", !GangwayPolicy.isStaleConnection(2, 3));
        checkTrue("connection from two cars back is stale", GangwayPolicy.isStaleConnection(1, 3));
    }

    private static void cacheDoesNotRememberBeforePackRegistration() {
        GangwayPolicy.reset();
        GangwayPolicy.record("first", vehicle("{\"script_texts\":[\"ctx.drawConnModel(model,0);\"]}"));
        checkTrue("unregistered train initially not legacy", !GangwayPolicy.isLegacyFormat("second"));
        checkTrue("unregistered train initially not self handled", !GangwayPolicy.isSelfHandled("second"));
        GangwayPolicy.record("second", vehicle("{\"script_texts\":[\"ctx.drawConnModel(model,0);\"]}"));
        checkTrue("late legacy registration invalidates previous negative lookup", GangwayPolicy.isLegacyFormat("second"));
        checkTrue("late self handled registration invalidates previous negative lookup", GangwayPolicy.isSelfHandled("second"));
    }

    private static void skippedModelGroupCannotBridgeTwoCars() {
        // Model-group counts vary 2 -> 1 -> 2; group zero must keep its
        // adjacent connection while group one must not bridge car 0 to car 2.
        int[] last = {GangwayPolicy.NO_CAR, GangwayPolicy.NO_CAR};
        int[] groups = {2, 1, 2};
        int[] edges = new int[3];
        for (int car=0;car<groups.length;car++) {
            for (int group=0;group<groups[car];group++) {
                if (last[group] != GangwayPolicy.NO_CAR && !GangwayPolicy.isStaleConnection(last[group],car)) {
                    edges[car]++;
                }
                last[group]=car;
            }
        }
        checkTrue("first adjacent edge drawn once", edges[1]==1);
        checkTrue("second edge ignores stale model group", edges[2]==1);
        checkTrue("revisiting the same car cannot reuse its own previous end", GangwayPolicy.isStaleConnection(2,2));
    }

    private static void checkTrue(String name, boolean value) {
        System.out.println((value ? "PASS " : "FAIL ") + name);
        if (!value) {
            failures++;
        }
    }
}
