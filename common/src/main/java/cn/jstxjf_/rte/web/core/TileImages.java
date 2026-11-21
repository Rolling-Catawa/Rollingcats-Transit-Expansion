package cn.jstxjf_.rte.web.core;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public final class TileImages {

    private static final int SIZE = TileMath.TILE_SIZE;
    private static final int HALF = SIZE / 2;

    private TileImages() {
    }

    public static int[] downsample(int[] topLeft, int[] topRight, int[] bottomLeft, int[] bottomRight) {
        final int[] result = new int[SIZE * SIZE];
        final int[][] children = {topLeft, topRight, bottomLeft, bottomRight};
        for (int child = 0; child < 4; child++) {
            final int[] source = children[child];
            if (source == null) {
                continue;
            }
            final int offsetX = (child & 1) * HALF;
            final int offsetZ = (child >> 1) * HALF;
            for (int z = 0; z < HALF; z++) {
                for (int x = 0; x < HALF; x++) {
                    int r = 0;
                    int g = 0;
                    int b = 0;
                    int count = 0;
                    for (int dz = 0; dz < 2; dz++) {
                        for (int dx = 0; dx < 2; dx++) {
                            final int pixel = source[(z * 2 + dz) * SIZE + x * 2 + dx];
                            if (pixel >>> 24 != 0) {
                                r += pixel >> 16 & 0xFF;
                                g += pixel >> 8 & 0xFF;
                                b += pixel & 0xFF;
                                count++;
                            }
                        }
                    }
                    if (count > 0) {
                        result[(offsetZ + z) * SIZE + offsetX + x] = 0xFF000000 | (r / count) << 16 | (g / count) << 8 | b / count;
                    }
                }
            }
        }
        return result;
    }

    public static byte[] encodePng(int[] argb) throws IOException {
        final BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, SIZE, SIZE, argb, 0, SIZE);
        final ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    public static int[] decodePng(byte[] data) throws IOException {
        final BufferedImage image = ImageIO.read(new ByteArrayInputStream(data));
        if (image == null || image.getWidth() != SIZE || image.getHeight() != SIZE) {
            throw new IOException("unexpected tile image");
        }
        final int[] argb = image.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
        for (int i = 0; i < argb.length; i++) {
            if (argb[i] >>> 24 == 0) {
                argb[i] = 0;
            }
        }
        return argb;
    }
}
