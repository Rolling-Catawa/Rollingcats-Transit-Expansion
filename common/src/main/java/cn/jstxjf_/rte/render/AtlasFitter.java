//#if MC>=11903
package cn.jstxjf_.rte.render;

import cn.jstxjf_.rte.ClientConfig;
import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.mixin.SpriteContentsAccessor;
import cn.jstxjf_.rte.util.AtlasBudget;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public final class AtlasFitter {

    private AtlasFitter() {
    }

    public static int maxSide(int supportedTextureSize) {
        final int configured = ClientConfig.atlasMaxSize;
        return configured > 0 ? Math.min(supportedTextureSize, configured) : supportedTextureSize;
    }

    public static List<AtlasBudget.Sprite> describe(List<SpriteContents> sprites) {
        final List<AtlasBudget.Sprite> result = new ArrayList<>(sprites.size());
        for (final SpriteContents contents : sprites) {
            final NativeImage image = ((SpriteContentsAccessor) contents).rte$getOriginalImage();
            final int width = Math.max(1, contents.width());
            final int height = Math.max(1, contents.height());
            result.add(new AtlasBudget.Sprite(width, height, Math.max(1, image.getWidth() / width), Math.max(1, image.getHeight() / height)));
        }
        return result;
    }

    public static int shrinkToFit(ResourceLocation atlas, List<SpriteContents> sprites, int mipLevel, int maxSide) {
        final List<AtlasBudget.Sprite> described = describe(sprites);
        final int limit = AtlasBudget.limitFor(described, mipLevel, maxSide);
        if (limit != AtlasBudget.UNLIMITED) {
            apply(atlas, sprites, limit, mipLevel, maxSide, AtlasBudget.area(described, AtlasBudget.UNLIMITED, mipLevel));
        }
        return limit;
    }

    public static int shrinkAfterFailure(ResourceLocation atlas, List<SpriteContents> sprites, int limit, int mipLevel, int maxSide) {
        final List<AtlasBudget.Sprite> described = describe(sprites);
        final int next = AtlasBudget.nextLimit(limit, described);
        if (next > 0) {
            apply(atlas, sprites, next, mipLevel, maxSide, AtlasBudget.area(described, AtlasBudget.UNLIMITED, mipLevel));
        }
        return next;
    }

    private static void apply(ResourceLocation atlas, List<SpriteContents> sprites, int limit, int mipLevel, int maxSide, long areaBefore) {
        int shrunk = 0;
        final List<String> examples = new ArrayList<>();
        for (final SpriteContents contents : sprites) {
            final SpriteContentsAccessor accessor = (SpriteContentsAccessor) contents;
            final NativeImage image = accessor.rte$getOriginalImage();
            final int frameWidth = contents.width();
            final int frameHeight = contents.height();
            final int[] frame = AtlasBudget.scaledFrame(frameWidth, frameHeight, limit, AtlasBudget.alignment(frameWidth, frameHeight, mipLevel));
            if (frame[0] == frameWidth && frame[1] == frameHeight) {
                continue;
            }
            final int columns = Math.max(1, image.getWidth() / frameWidth);
            final int rows = Math.max(1, image.getHeight() / frameHeight);
            final int[] pixels = new int[image.getWidth() * image.getHeight()];
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    pixels[y * image.getWidth() + x] = image.getPixelRGBA(x, y);
                }
            }
            final int[] scaled = AtlasBudget.resample(pixels, image.getWidth(), image.getHeight(), columns, rows, frameWidth, frameHeight, frame[0], frame[1]);
            final int targetWidth = frame[0] * columns;
            final int targetHeight = frame[1] * rows;
            final NativeImage replacement = new NativeImage(targetWidth, targetHeight, false);
            for (int y = 0; y < targetHeight; y++) {
                for (int x = 0; x < targetWidth; x++) {
                    replacement.setPixelRGBA(x, y, scaled[y * targetWidth + x]);
                }
            }
            accessor.rte$setOriginalImage(replacement);
            accessor.rte$setByMipLevel(new NativeImage[]{replacement});
            accessor.rte$setWidth(frame[0]);
            accessor.rte$setHeight(frame[1]);
            image.close();
            if (examples.size() < 5) {
                examples.add(contents.name() + " " + frameWidth + "x" + frameHeight + "->" + frame[0] + "x" + frame[1]);
            }
            shrunk++;
        }
        final long areaAfter = AtlasBudget.area(describe(sprites), AtlasBudget.UNLIMITED, mipLevel);
        RTE.LOGGER.warn("[AtlasFit] {} would not fit in {}x{}; shrank {} sprite(s) to at most {}px ({} MB -> {} MB). e.g. {}",
            atlas, maxSide, maxSide, shrunk, limit, areaBefore * 4 / 1048576L, areaAfter * 4 / 1048576L, examples);
    }
}
//#endif
