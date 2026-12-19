import cn.jstxjf_.rte.util.LegacyTextureNames;

public class LegacyTextureNamesTest {

    private static void check(String name, boolean expected) {
        if (LegacyTextureNames.isNestedDefault(name) != expected) {
            throw new AssertionError(name + " should be " + expected);
        }
    }

    public static void main(String[] args) {
        check("crt3/default.png", true);
        check("crt3\\Default.PNG\r", true);
        check("default.png", false);
        check("crt3/classic.png", false);
        check("crt3/mydefault.png", false);
        check("", false);
        check(null, false);
        System.out.println("LegacyTextureNames OK");
    }
}
