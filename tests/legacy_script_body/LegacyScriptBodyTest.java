import cn.jstxjf_.rte.util.LegacyScriptBody;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class LegacyScriptBodyTest {

    private static int failures;

    public static void main(String[] args) {
        bodyKeepsTheBaseLengthBecauseMtrAddsTheGap();
        bodyCarriesWidthAndNoDoors();
        malformedSizesGiveNoBody();
        if (failures > 0) {
            System.out.println("LegacyScriptBodyTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("LegacyScriptBodyTest OK");
    }

    private static JsonObject body(String size) {
        final String json = LegacyScriptBody.bodyJson(size);
        return json == null ? null : JsonParser.parseString(json).getAsJsonObject();
    }

    private static void bodyKeepsTheBaseLengthBecauseMtrAddsTheGap() {
        check("train_19_2 length", 19, body("19_2").get("length").getAsDouble());
        check("train_24_2 length", 24, body("24_2").get("length").getAsDouble());
        check("fractional length", 22.5, body("22.5_3").get("length").getAsDouble());
    }

    private static void bodyCarriesWidthAndNoDoors() {
        final JsonObject body = body("19_2");
        check("width", 2, body.get("width").getAsDouble());
        check("door_max", 0, body.get("door_max").getAsDouble());
        checkTrue("transport mode", "TRAIN".equals(body.get("transport_mode").getAsString()));
    }

    private static void malformedSizesGiveNoBody() {
        checkTrue("missing width", LegacyScriptBody.bodyJson("19") == null);
        checkTrue("not a number", LegacyScriptBody.bodyJson("a_b") == null);
        checkTrue("null", LegacyScriptBody.bodyJson(null) == null);
    }

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) > 1e-9) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " got " + actual);
        }
    }

    private static void checkTrue(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
