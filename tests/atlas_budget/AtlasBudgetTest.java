import cn.jstxjf_.rte.util.AtlasBudget;
import cn.jstxjf_.rte.util.AtlasBudget.Sprite;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AtlasBudgetTest {

    private static int failures;

    private static void check(String name, boolean ok, String detail) {
        if (!ok) {
            failures++;
            System.out.println("FAIL " + name + " " + detail);
        }
    }

    private static void eq(String name, long expected, long actual) {
        check(name, expected == actual, "expected " + expected + " got " + actual);
    }

    private static void eq(String name, int[] expected, int[] actual) {
        check(name, Arrays.equals(expected, actual), "expected " + Arrays.toString(expected) + " got " + Arrays.toString(actual));
    }

    private static List<Sprite> repeat(int count, int width, int height) {
        final List<Sprite> sprites = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            sprites.add(new Sprite(width, height, 1, 1));
        }
        return sprites;
    }

    private static int px(int a, int b, int g, int r) {
        return (a << 24) | (b << 16) | (g << 8) | r;
    }

    public static void main(String[] args) {
        eq("alignment square", 16, AtlasBudget.alignment(64, 64, 4));
        eq("alignment uneven", 16, AtlasBudget.alignment(48, 32, 4));
        eq("alignment small factor", 8, AtlasBudget.alignment(24, 32, 4));
        eq("alignment odd sizes", 4, AtlasBudget.alignment(300, 200, 4));
        eq("alignment no mip", 1, AtlasBudget.alignment(64, 64, 0));

        eq("scale big", new int[]{256, 128}, AtlasBudget.scaledFrame(1024, 512, 256, 16));
        eq("scale keeps alignment", new int[]{32, 32}, AtlasBudget.scaledFrame(48, 48, 32, 16));
        eq("scale odd sizes keep their ratio", new int[]{60, 36}, AtlasBudget.scaledFrame(100, 60, 64, 4));
        eq("scale keeps a two to one ratio", new int[]{256, 128}, AtlasBudget.scaledFrame(288, 144, 256, 16));
        eq("scale keeps a five to three ratio", new int[]{480, 288}, AtlasBudget.scaledFrame(1000, 600, 512, 8));
        eq("scale falls back when the ratio cannot fit", new int[]{16, 16}, AtlasBudget.scaledFrame(48, 32, 16, 16));
        eq("scale never below alignment", new int[]{16, 16}, AtlasBudget.scaledFrame(16, 16, 8, 16));
        eq("scale within limit untouched", new int[]{64, 32}, AtlasBudget.scaledFrame(64, 32, 64, 16));
        eq("scale unlimited untouched", new int[]{64, 64}, AtlasBudget.scaledFrame(64, 64, AtlasBudget.UNLIMITED, 16));

        eq("budget area", 891289L, AtlasBudget.budgetArea(1024));

        eq("fits untouched", AtlasBudget.UNLIMITED, AtlasBudget.limitFor(repeat(10, 16, 16), 4, 1024));

        final List<Sprite> crowded = repeat(4, 1024, 1024);
        crowded.addAll(repeat(100, 16, 16));
        eq("overflow picks largest fitting limit", 256, AtlasBudget.limitFor(crowded, 4, 1024));
        check("overflow result fits", AtlasBudget.fits(crowded, 256, 4, 1024), "");
        check("one step larger does not fit", !AtlasBudget.fits(crowded, 512, 4, 1024), "");

        final List<Sprite> tall = new ArrayList<>();
        tall.add(new Sprite(64, 64, 1, 64));
        eq("tall animation shrinks for side limit", 32, AtlasBudget.limitFor(tall, 4, 2048));

        eq("padded area", 32L * 32 + 16L * 16, AtlasBudget.area(List.of(new Sprite(20, 20, 1, 1), new Sprite(16, 16, 1, 1)), AtlasBudget.UNLIMITED, 4));

        eq("impossible returns floor", AtlasBudget.MIN_LIMIT, AtlasBudget.limitFor(repeat(100000, 64, 64), 4, 256));

        final List<Sprite> retry = repeat(3, 1024, 1024);
        eq("retry from unlimited halves largest", 512, AtlasBudget.nextLimit(AtlasBudget.UNLIMITED, retry));
        eq("retry halves", 16, AtlasBudget.nextLimit(32, retry));
        eq("retry stops at floor", -1, AtlasBudget.nextLimit(16, retry));
        eq("retry from unlimited with odd largest", 512, AtlasBudget.nextLimit(AtlasBudget.UNLIMITED, repeat(1, 1000, 600)));

        final int[] frames = {
            px(255, 0, 0, 0), px(255, 0, 0, 100), px(255, 0, 40, 0), px(255, 0, 40, 0),
            px(255, 0, 0, 200), px(255, 0, 0, 100), px(255, 0, 40, 0), px(255, 0, 40, 0),
        };
        eq("resample averages each frame on its own", new int[]{px(255, 0, 0, 100), px(255, 0, 40, 0)},
            AtlasBudget.resample(frames, 4, 2, 2, 1, 2, 2, 1, 1));
        eq("transparent pixels do not darken the colour", new int[]{px(127, 0, 0, 200)},
            AtlasBudget.resample(new int[]{px(255, 0, 0, 200), px(0, 0, 0, 0)}, 2, 1, 1, 1, 2, 1, 1, 1));
        eq("fully transparent stays transparent", new int[]{0},
            AtlasBudget.resample(new int[]{0, 0, 0, 0}, 2, 2, 1, 1, 2, 2, 1, 1));
        final int[] grid = new int[16];
        for (int i = 0; i < 16; i++) {
            grid[i] = i * 0x01010101;
        }
        eq("resample identity", grid, AtlasBudget.resample(grid, 4, 4, 1, 1, 4, 4, 4, 4));

        if (failures == 0) {
            System.out.println("AtlasBudgetTest OK");
        }
        System.exit(failures == 0 ? 0 : 1);
    }
}
