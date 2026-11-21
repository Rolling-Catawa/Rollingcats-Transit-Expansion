import cn.jstxjf_.rte.web.core.TileImages;

import java.util.Arrays;

public class TileImagesTest {

    public static void main(String[] args) throws Exception {
        final int size = 256 * 256;
        final int[] red = new int[size];
        Arrays.fill(red, 0xFFFF0000);
        final int[] all = TileImages.downsample(red, red, red, red);
        check(all.length == size && all[0] == 0xFFFF0000 && all[size - 1] == 0xFFFF0000, "four red tiles stay red");

        final int[] corner = TileImages.downsample(red, null, null, null);
        check(corner[0] == 0xFFFF0000 && corner[127 * 256 + 127] == 0xFFFF0000, "top left quarter red");
        check(corner[128] == 0 && corner[128 * 256] == 0, "missing children are transparent");

        final int[] half = new int[size];
        for (int z = 0; z < 256; z++) {
            for (int x = 0; x < 256; x++) {
                half[z * 256 + x] = (x % 2 == 0) ? 0xFFFF0000 : 0;
            }
        }
        check(TileImages.downsample(half, null, null, null)[0] == 0xFFFF0000, "transparent pixels do not darken the average");

        final int[] mixed = new int[size];
        mixed[0] = 0xFF102030;
        mixed[1] = 0xFF305070;
        check(TileImages.downsample(mixed, null, null, null)[0] == 0xFF203850, "average of opaque pixels");

        final int[] image = new int[size];
        image[0] = 0xFF123456;
        image[1] = 0;
        image[2] = 0xFFFFFFFF;
        check(Arrays.equals(TileImages.decodePng(TileImages.encodePng(image)), image), "png round trip keeps transparency");
        System.out.println("TileImagesTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
