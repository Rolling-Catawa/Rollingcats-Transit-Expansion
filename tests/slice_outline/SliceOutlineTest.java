import cn.jstxjf_.rte.render.SliceOutline;
import cn.jstxjf_.rte.render.SliceOutline.Cell;
import cn.jstxjf_.rte.render.SliceOutline.Line;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SliceOutlineTest {

    private static int failures;

    public static void main(String[] args) {
        check("a single block has twelve edges", 12, SliceOutline.build(box(1, 1, 1, 0)));
        check("a row of blocks merges into one box", 12, SliceOutline.build(box(40, 1, 1, 0)));
        check("a solid block hides its inner edges", 12, SliceOutline.build(box(6, 5, 4, 0)));

        final List<Line> row = SliceOutline.build(box(40, 1, 1, 0));
        check("long edges span the whole row", 4, row.stream().filter(line -> line.axis() == 0 && line.length() == 40).toList());

        final Map<Cell, Integer> mixed = box(2, 1, 1, 0);
        mixed.put(new Cell(-2, -3, -3), 1);
        check("blocks of another kind keep a border between them", 20, SliceOutline.build(mixed));

        final Map<Cell, Integer> diagonal = new HashMap<>();
        diagonal.put(new Cell(0, 0, 0), 0);
        diagonal.put(new Cell(1, 1, 0), 0);
        check("diagonal neighbours merge the edges that meet", 19, SliceOutline.build(diagonal));

        check("nothing to draw", 0, SliceOutline.build(new HashMap<>()));
        if (failures > 0) {
            System.out.println("SliceOutlineTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("SliceOutlineTest OK");
    }

    private static Map<Cell, Integer> box(int width, int height, int depth, int kind) {
        final Map<Cell, Integer> cells = new HashMap<>();
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                for (int z = 0; z < depth; z++) {
                    cells.put(new Cell(x - 3, y - 3, z - 3), kind);
                }
            }
        }
        return cells;
    }

    private static void check(String name, int expected, List<Line> lines) {
        if (lines.size() != expected) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " lines, got " + lines.size());
        }
    }
}
