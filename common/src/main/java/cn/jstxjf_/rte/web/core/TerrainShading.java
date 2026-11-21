package cn.jstxjf_.rte.web.core;

public final class TerrainShading {

    private static final int BRIGHT = 255;
    private static final int NORMAL = 220;
    private static final int DARK = 180;

    private TerrainShading() {
    }

    public static int shade(int rgb, int height, int northHeight, int waterDepth, int x, int z) {
        if (rgb == 0) {
            return 0;
        }
        final int parity = (x + z) & 1;
        final int brightness;
        if (waterDepth > 0) {
            final double value = waterDepth * 0.1 + parity * 0.2;
            brightness = value < 0.5 ? BRIGHT : value > 0.9 ? DARK : NORMAL;
        } else {
            final double value = (height - northHeight) + (parity - 0.5) * 0.4;
            brightness = value > 0.6 ? BRIGHT : value < -0.6 ? DARK : NORMAL;
        }
        final int r = (rgb >> 16 & 0xFF) * brightness / 255;
        final int g = (rgb >> 8 & 0xFF) * brightness / 255;
        final int b = (rgb & 0xFF) * brightness / 255;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
