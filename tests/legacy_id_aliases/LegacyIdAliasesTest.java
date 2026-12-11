import cn.jstxjf_.rte.data.LegacyIdAliases;

public class LegacyIdAliasesTest {

    private static int failures;

    private static void eq(String name, String expected, String actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }

    public static void main(String[] args) {
        eq("ante direct node", "rte:direct_node", LegacyIdAliases.alias("mtrsteamloco", "direct_node", false));
        eq("mtr owns eye candy", null, LegacyIdAliases.alias("mtrsteamloco", "eye_candy", false));
        eq("registered legacy id untouched", null, LegacyIdAliases.alias("mtrsteamloco", "direct_node", true));
        eq("ante other block", null, LegacyIdAliases.alias("mtrsteamloco", "departure_bell", false));
        eq("rte id untouched", null, LegacyIdAliases.alias("rte", "direct_node", false));
        eq("vanilla untouched", null, LegacyIdAliases.alias("minecraft", "stone", false));
        eq("mtr untouched", null, LegacyIdAliases.alias("mtr", "rail_node", false));
        if (failures > 0) {
            System.exit(1);
        }
        System.out.println("LegacyIdAliasesTest OK");
    }
}
