import cn.jstxjf_.rte.web.core.TerrainShading;

public class TerrainShadingTest {

    public static void main(String[] args) {
        final int rgb = 0x7FB238;
        check(TerrainShading.shade(rgb, 64, 64, 0, 0, 0) == scaled(rgb, 220), "flat ground is normal");
        check(TerrainShading.shade(rgb, 65, 64, 0, 0, 0) == scaled(rgb, 255), "higher than north is bright");
        check(TerrainShading.shade(rgb, 63, 64, 0, 0, 0) == scaled(rgb, 180), "lower than north is dark");
        check(TerrainShading.shade(rgb, 64, 64, 1, 0, 0) == scaled(rgb, 255), "shallow water is bright");
        check(TerrainShading.shade(rgb, 64, 64, 10, 0, 0) == scaled(rgb, 180), "deep water is dark");
        check(TerrainShading.shade(rgb, 64, 64, 4, 1, 0) == scaled(rgb, 220), "medium water is normal");
        check(TerrainShading.shade(0, 64, 64, 0, 0, 0) == 0, "no colour is transparent");
        check((TerrainShading.shade(rgb, 64, 64, 0, 0, 0) >>> 24) == 0xFF, "opaque");
        System.out.println("TerrainShadingTest passed");
    }

    private static int scaled(int rgb, int brightness) {
        final int r = (rgb >> 16 & 0xFF) * brightness / 255;
        final int g = (rgb >> 8 & 0xFF) * brightness / 255;
        final int b = (rgb & 0xFF) * brightness / 255;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
