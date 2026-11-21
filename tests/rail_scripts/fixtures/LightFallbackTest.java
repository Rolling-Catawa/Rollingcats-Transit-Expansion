import cn.jstxjf_.rte.util.LightFallback;

import java.util.Arrays;

public class LightFallbackTest {

    public static void main(String[] args) {
        same(LightFallback.resolve(12, 15, false, new int[][]{{0, 0}}), 12, 15, "open air keeps its own light");
        same(LightFallback.resolve(0, 0, true, new int[][]{{3, 10}, {5, 8}}), 5, 10, "a rail inside a solid block takes the brightest neighbours");
        same(LightFallback.resolve(0, 0, false, new int[][]{{0, 15}, {2, 14}}), 2, 15, "a rail inside a light-absorbing block is not drawn black");
        same(LightFallback.resolve(0, 0, false, new int[][]{{0, 0}}), 0, 0, "a dark place stays dark");
        same(LightFallback.resolve(4, 0, true, new int[][]{}), 4, 0, "no usable neighbour keeps the sampled light");
        System.out.println("LightFallbackTest passed");
    }

    private static void same(int[] actual, int block, int sky, String message) {
        if (actual[0] != block || actual[1] != sky) {
            throw new AssertionError(message + ": " + Arrays.toString(actual));
        }
    }
}
