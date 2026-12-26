import cn.jstxjf_.rte.item.SliceGrid;

public class SliceGridTest {

    private static int failures;

    public static void main(String[] args) {
        final int[] larger = SliceGrid.resizeMapping(11, 11, 13, 13);
        check("larger grid covers every cell", larger.length == 169);
        check("larger grid keeps the centre", larger[6 * 13 + 6] == 5 * 11 + 5);
        check("larger grid leaves the border empty", larger[0] == -1 && larger[168] == -1);
        check("larger grid keeps the old corner", larger[13 + 1] == 0);
        final int[] smaller = SliceGrid.resizeMapping(11, 11, 3, 5);
        check("smaller grid covers every cell", smaller.length == 15);
        check("smaller grid keeps the centre", smaller[2 * 3 + 1] == 5 * 11 + 5);
        for (final int index : smaller) {
            check("smaller grid only reads old cells", index >= 0 && index < 121);
        }
        final int[] mixed = SliceGrid.resizeMapping(11, 11, 21, 3);
        check("wide and low grid keeps the centre", mixed[21 + 10] == 5 * 11 + 5);
        System.out.println("SliceGridTest " + (failures == 0 ? "OK" : failures + " FAILED"));
        System.exit(failures == 0 ? 0 : 1);
    }

    private static void check(String name, boolean passed) {
        if (!passed) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
