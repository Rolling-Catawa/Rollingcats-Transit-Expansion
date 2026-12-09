import cn.jstxjf_.rte.item.SliceDirection;

public final class SliceDirectionTest {

    private static int failures;

    public static void main(String[] args) {
        check("player looks along the stored rail direction", !SliceDirection.reversed(0, 1, 0, 1));
        check("player looks against the stored rail direction", SliceDirection.reversed(0, -1, 0, 1));
        check("diagonal look still counts as along", !SliceDirection.reversed(0.6, 0.8, 0, 1));
        check("diagonal look against", SliceDirection.reversed(-0.6, -0.8, 0.2, 1));
        check("reversed walk starts at the far end", Math.abs(SliceDirection.railDistance(true, 2, 50) - 48) < 1e-9);
        check("forward walk keeps the distance", Math.abs(SliceDirection.railDistance(false, 2, 50) - 2) < 1e-9);
        if (failures > 0) {
            System.out.println("SliceDirectionTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("SliceDirectionTest OK");
    }

    private static void check(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
