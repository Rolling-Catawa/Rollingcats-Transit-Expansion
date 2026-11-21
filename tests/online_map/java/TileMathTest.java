import cn.jstxjf_.rte.web.core.TileMath;

public class TileMathTest {

    public static void main(String[] args) {
        check(TileMath.TILE_SIZE == 256 && TileMath.MAX_LEVEL == 6, "constants");
        check(TileMath.tileOf(-1, 0) == -1, "negative block");
        check(TileMath.tileOf(255, 0) == 0, "last block of tile zero");
        check(TileMath.tileOf(256, 0) == 1, "first block of tile one");
        check(TileMath.tileOf(-513, 1) == -2, "level one covers 512 blocks");
        check(TileMath.tileOf(-512, 1) == -1, "level one boundary");
        check(TileMath.pixelOf(-1) == 255 && TileMath.pixelOf(256) == 0 && TileMath.pixelOf(300) == 44, "pixel inside tile");
        check(TileMath.parent(-1) == -1 && TileMath.parent(3) == 1 && TileMath.parent(-2) == -1 && TileMath.parent(-3) == -2, "parent tile");
        System.out.println("TileMathTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
