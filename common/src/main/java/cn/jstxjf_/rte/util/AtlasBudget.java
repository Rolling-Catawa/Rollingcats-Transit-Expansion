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
        final int divisor = gcd(frameWidth, frameHeight);
        final long ratioWidth = (long) (frameWidth / divisor) * alignment;
        final long ratioHeight = (long) (frameHeight / divisor) * alignment;
        final long multiple = limit / Math.max(ratioWidth, ratioHeight);
        if (multiple >= 1) {
            return new int[]{(int) (ratioWidth * multiple), (int) (ratioHeight * multiple)};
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
            final int frameY = (y / newFrameHeight) * frameHeight;
            final int inner = y % newFrameHeight;
            final int fromY = frameY + inner * frameHeight / newFrameHeight;
            final int toY = Math.min(sourceHeight, Math.max(fromY + 1, frameY + (inner + 1) * frameHeight / newFrameHeight));
            for (int x = 0; x < targetWidth; x++) {
                final int frameX = (x / newFrameWidth) * frameWidth;
                final int innerX = x % newFrameWidth;
                final int fromX = frameX + innerX * frameWidth / newFrameWidth;
                final int toX = Math.min(sourceWidth, Math.max(fromX + 1, frameX + (innerX + 1) * frameWidth / newFrameWidth));
                target[y * targetWidth + x] = average(source, sourceWidth, Math.min(fromX, sourceWidth - 1), toX, Math.min(fromY, sourceHeight - 1), toY);
            }
        }
        return target;
    }

    private static int average(int[] source, int sourceWidth, int fromX, int toX, int fromY, int toY) {
        if (toX - fromX <= 1 && toY - fromY <= 1) {
            return source[fromY * sourceWidth + fromX];
        }
        long alphaSum = 0;
        long blueSum = 0;
        long greenSum = 0;
        long redSum = 0;
        int count = 0;
        for (int y = fromY; y < toY; y++) {
            for (int x = fromX; x < toX; x++) {
                final int pixel = source[y * sourceWidth + x];
                final int alpha = pixel >>> 24;
                alphaSum += alpha;
                blueSum += (long) ((pixel >> 16) & 0xFF) * alpha;
                greenSum += (long) ((pixel >> 8) & 0xFF) * alpha;
                redSum += (long) (pixel & 0xFF) * alpha;
                count++;
            }
        }
        if (alphaSum == 0) {
            return 0;
        }
        final int alpha = (int) (alphaSum / count);
        final int blue = (int) (blueSum / alphaSum);
        final int green = (int) (greenSum / alphaSum);
        final int red = (int) (redSum / alphaSum);
        return (alpha << 24) | (blue << 16) | (green << 8) | red;
    }

    private static int gcd(int a, int b) {
        while (b != 0) {
            final int next = a % b;
            a = b;
            b = next;
        }
        return Math.max(1, a);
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
