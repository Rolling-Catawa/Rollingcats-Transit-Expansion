import cn.jstxjf_.rte.web.core.DelaySpeedRules;

public class DelaySpeedRulesTest {

    private static final double KMH = 1 / 3600D;

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) > 1e-9) {
            throw new AssertionError(name + ": expected " + expected + ", actual " + actual);
        }
    }

    public static void main(String[] args) {
        check("raised target does not brake", -1, DelaySpeedRules.upcoming(80 * KMH, Double.NaN, 2, 120 * KMH));
        check("equal target does not brake", -1, DelaySpeedRules.upcoming(60 * KMH, Double.NaN, 2, 120 * KMH));
        check("real slowdown still brakes", 50 * KMH, DelaySpeedRules.upcoming(50 * KMH, Double.NaN, 2, 120 * KMH));
        check("punctual train brakes", 60 * KMH, DelaySpeedRules.upcoming(60 * KMH, Double.NaN, 1, 80 * KMH));
        check("no slower section", -1, DelaySpeedRules.upcoming(-1, Double.NaN, 2, 120 * KMH));
        check("dispatch limit brakes", 20 * KMH, DelaySpeedRules.upcoming(-1, 40 * KMH, 2, 120 * KMH));
        check("dispatch limit above speed does not jump", -1, DelaySpeedRules.upcoming(-1, 140 * KMH, 2, 120 * KMH));
        check("slower of section and dispatch limit", 30 * KMH, DelaySpeedRules.upcoming(30 * KMH, 100 * KMH, 2, 120 * KMH));
        check("loose dispatch limit keeps section", 50 * KMH, DelaySpeedRules.upcoming(50 * KMH, 300 * KMH, 2, 120 * KMH));
        System.out.println("DelaySpeedRules OK");
    }
}
