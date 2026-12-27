package cn.jstxjf_.rte.item;

import java.util.Arrays;

public final class SliceGrid {

    private SliceGrid() {
    }

    public static int[] resizeMapping(int oldWidth, int oldHeight, int width, int height) {
        final int[] mapping = new int[width * height];
        Arrays.fill(mapping, -1);
        for (int y = 0; y < height; y++) {
            final int oldY = y - height / 2 + oldHeight / 2;
            if (oldY < 0 || oldY >= oldHeight) {
                continue;
            }
            for (int x = 0; x < width; x++) {
                final int oldX = x - width / 2 + oldWidth / 2;
                if (oldX >= 0 && oldX < oldWidth) {
                    mapping[y * width + x] = oldY * oldWidth + oldX;
                }
            }
        }
        return mapping;
    }
}
