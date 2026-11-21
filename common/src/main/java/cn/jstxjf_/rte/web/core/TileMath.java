package cn.jstxjf_.rte.web.core;

public final class TileMath {

    public static final int TILE_SIZE = 256;
    public static final int MAX_LEVEL = 6;

    private TileMath() {
    }

    public static int tileOf(int block, int level) {
        return Math.floorDiv(block, TILE_SIZE << level);
    }

    public static int pixelOf(int block) {
        return Math.floorMod(block, TILE_SIZE);
    }

    public static int parent(int tile) {
        return Math.floorDiv(tile, 2);
    }
}
