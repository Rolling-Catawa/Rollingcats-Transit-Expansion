import cn.jstxjf_.rte.gui.imgui.UiScale;

public final class UiScaleTest {

    private static int failures;

    public static void main(String[] args) {
        check("1080p stays 1x", 1.0, UiScale.resolve(0, 1080));
        check("smaller windows stay 1x", 1.0, UiScale.resolve(0, 720));
        check("1440p", 1.25, UiScale.resolve(0, 1440));
        check("issue screenshot 1904 high", 1.75, UiScale.resolve(0, 1904));
        check("4k", 2.0, UiScale.resolve(0, 2160));
        check("capped at 3x", 3.0, UiScale.resolve(0, 5000));
        check("manual override", 1.5, UiScale.resolve(1.5, 2160));
        check("manual clamped low", 0.75, UiScale.resolve(0.1, 1080));
        check("manual clamped high", 3.0, UiScale.resolve(9, 1080));
        check("unknown height", 1.0, UiScale.resolve(0, 0));
        if (failures > 0) {
            System.out.println("UiScaleTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("UiScaleTest OK");
    }

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) > 1e-9) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " got " + actual);
        }
    }
}
