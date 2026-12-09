package cn.jstxjf_.rte.util;

import java.util.List;

public final class AtlasBudget {

    public static final int UNLIMITED = Integer.MAX_VALUE;
    public static final int MIN_LIMIT = 16;
    private static final int FILL_PERCENT = 85;

    private AtlasBudget() {
    }

    public record Sprite(int frameWidth, int frameHeight, int columns, int rows) {
    }

    public static int alignment(int frameWidth, int frameHeight, int mipLevel) {
        return Math.min(1 << mipLevel, Math.min(Integer.lowestOneBit(frameWidth), Integer.lowestOneBit(frameHeight)));
    }

    public static int[] scaledFrame(int frameWidth, int frameHeight, int limit, int alignment) {
        if (Math.max(frameWidth, frameHeight) <= limit) {
            return new int[]{frameWidth, frameHeight};
        }
        int factor = 1;
        while (Math.max(frameWidth, frameHeight) / factor > limit) {
            factor *= 2;
        }
        return new int[]{alignDown(frameWidth / factor, alignment), alignDown(frameHeight / factor, alignment)};
    }

    public static long budgetArea(int maxSide) {
        return (long) maxSide * maxSide * FILL_PERCENT / 100;
    }

    public static long area(List<Sprite> sprites, int limit, int mipLevel) {
        long total = 0;
        for (final Sprite sprite : sprites) {
            final int[] padded = paddedImage(sprite, limit, mipLevel);
            total += (long) padded[0] * padded[1];
        }
        return total;
    }

    public static boolean fits(List<Sprite> sprites, int limit, int mipLevel, int maxSide) {
        long total = 0;
        for (final Sprite sprite : sprites) {
            final int[] padded = paddedImage(sprite, limit, mipLevel);
            if (padded[0] > maxSide || padded[1] > maxSide) {
                return false;
            }
            total += (long) padded[0] * padded[1];
        }
        return total <= budgetArea(maxSide);
    }

    public static int limitFor(List<Sprite> sprites, int mipLevel, int maxSide) {
        if (fits(sprites, UNLIMITED, mipLevel, maxSide)) {
            return UNLIMITED;
        }
        int limit = nextLimit(UNLIMITED, sprites);
        while (limit > 0) {
            if (fits(sprites, limit, mipLevel, maxSide)) {
                return limit;
            }
            limit = nextLimit(limit, sprites);
        }
        return MIN_LIMIT;
    }

    public static int nextLimit(int limit, List<Sprite> sprites) {
        int next;
        if (limit == UNLIMITED) {
            int largest = 0;
            for (final Sprite sprite : sprites) {
                largest = Math.max(largest, Math.max(sprite.frameWidth(), sprite.frameHeight()));
            }
            next = Integer.highestOneBit(Math.max(largest, 1));
            if (next == largest) {
                next /= 2;
            }
        } else {
            next = limit / 2;
        }
        return next < MIN_LIMIT ? -1 : next;
    }

    public static int[] resample(int[] source, int sourceWidth, int sourceHeight, int columns, int rows,
                                 int frameWidth, int frameHeight, int newFrameWidth, int newFrameHeight) {
        final int targetWidth = newFrameWidth * columns;
        final int targetHeight = newFrameHeight * rows;
        final int[] target = new int[targetWidth * targetHeight];
        for (int y = 0; y < targetHeight; y++) {
            final int sourceY = Math.min(sourceHeight - 1, (y / newFrameHeight) * frameHeight + (y % newFrameHeight) * frameHeight / newFrameHeight);
            for (int x = 0; x < targetWidth; x++) {
                final int sourceX = Math.min(sourceWidth - 1, (x / newFrameWidth) * frameWidth + (x % newFrameWidth) * frameWidth / newFrameWidth);
                target[y * targetWidth + x] = source[sourceY * sourceWidth + sourceX];
            }
        }
        return target;
    }

    private static int[] paddedImage(Sprite sprite, int limit, int mipLevel) {
        final int[] frame = scaledFrame(sprite.frameWidth(), sprite.frameHeight(), limit,
            alignment(sprite.frameWidth(), sprite.frameHeight(), mipLevel));
        return new int[]{padTo(frame[0] * sprite.columns(), mipLevel), padTo(frame[1] * sprite.rows(), mipLevel)};
    }

    private static int padTo(int value, int mipLevel) {
        final int unit = 1 << mipLevel;
        return (value + unit - 1) / unit * unit;
    }

    private static int alignDown(int value, int alignment) {
        return Math.max(alignment, value - value % alignment);
    }
}
