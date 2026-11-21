package cn.jstxjf_.rte.util;

public final class LightFallback {

    private LightFallback() {
    }

    public static boolean needsFallback(int block, int sky, boolean blocked) {
        return blocked || block <= 0 && sky <= 0;
    }

    public static int[] resolve(int block, int sky, boolean blocked, int[][] neighbours) {
        if (!needsFallback(block, sky, blocked)) {
            return new int[]{block, sky};
        }
        int bestBlock = -1;
        int bestSky = -1;
        for (final int[] neighbour : neighbours) {
            bestBlock = Math.max(bestBlock, neighbour[0]);
            bestSky = Math.max(bestSky, neighbour[1]);
        }
        return bestBlock < 0 ? new int[]{block, sky} : new int[]{bestBlock, bestSky};
    }
}
