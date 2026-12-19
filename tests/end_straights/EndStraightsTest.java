import cn.jstxjf_.rte.util.EndStraights;

public class EndStraightsTest {

    private static void check(String name, double start, double end, double[] actual) {
        if (Math.abs(actual[0] - start) > 1E-9 || Math.abs(actual[1] - end) > 1E-9) {
            throw new AssertionError(name + ": expected " + start + " and " + end + ", actual " + actual[0] + " and " + actual[1]);
        }
    }

    public static void main(String[] args) {
        check("straight then arc", 23, 0, EndStraights.of(23, true, 80, false));
        check("arc then straight", 0, 15, EndStraights.of(80, false, 15, true));
        check("two arcs", 0, 0, EndStraights.of(80, false, 60, false));
        check("single arc", 0, 0, EndStraights.of(80, false, 0, true));
        check("single arc stored second", 0, 0, EndStraights.of(0, true, 80, false));
        check("single straight", 50, 50, EndStraights.of(50, true, 0, true));
        check("two straights", 90, 90, EndStraights.of(50, true, 40, true));
        check("empty", 0, 0, EndStraights.of(0, true, 0, true));
        System.out.println("EndStraights PASS");
    }
}
