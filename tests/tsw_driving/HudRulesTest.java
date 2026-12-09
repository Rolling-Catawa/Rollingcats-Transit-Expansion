import cn.jstxjf_.rte.physics.HudRules;

public final class HudRulesTest {

    private static int failures;

    public static void main(String[] args) {
        checkTrue("overspeed red", HudRules.speedColor(81, 80) == 0xFFE04848);
        checkTrue("at limit white", HudRules.speedColor(80, 80) == 0xFFFFFFFF);
        checkTrue("no limit white", HudRules.speedColor(50, Double.NaN) == 0xFFFFFFFF);
        checkTrue("lower limit ahead warns", HudRules.nextLimitWarns(80, 40, 500));
        checkTrue("higher limit ahead quiet", !HudRules.nextLimitWarns(40, 80, 500));
        checkTrue("unknown limit quiet", !HudRules.nextLimitWarns(80, Double.NaN, Double.NaN));
        checkTrue("close blinks", HudRules.blinks(250));
        checkTrue("300 m does not blink", !HudRules.blinks(300));
        checkTrue("unknown distance does not blink", !HudRules.blinks(Double.NaN));
        if (failures > 0) {
            System.out.println("HudRulesTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("HudRulesTest OK");
    }

    private static void checkTrue(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
