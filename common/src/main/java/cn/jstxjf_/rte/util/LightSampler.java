package cn.jstxjf_.rte.util;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

import java.util.ArrayList;
import java.util.List;

public final class LightSampler {

    private static final int[][] FALLBACK_OFFSETS = {
        {0, 1, 0}, {0, 2, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}
    };
    private static final ThreadLocal<boolean[]> UNREADY = ThreadLocal.withInitial(() -> new boolean[1]);

    private LightSampler() {
    }

    public static void beginBatch() {
        UNREADY.get()[0] = false;
    }

    public static boolean batchSawUnreadyLight() {
        return UNREADY.get()[0];
    }

    public static int packed(Level level, double x, double y, double z) {
        return packed(level, cn.jstxjf_.rte.compat.McCompat.blockPos(x, y, z));
    }

    public static int packed(Level level, BlockPos pos) {
        if (level == null) {
            return 0;
        }
        if (!lightReady(level, pos)) {
            UNREADY.get()[0] = true;
        }
        final int block = level.getBrightness(LightLayer.BLOCK, pos);
        final int sky = level.getBrightness(LightLayer.SKY, pos);
        final boolean blocked = occludes(level, pos);
        final boolean skyVisible = skyVisible(level, pos);
        final List<int[]> neighbours = new ArrayList<>(FALLBACK_OFFSETS.length);
        if (LightFallback.needsFallback(block, sky, blocked)) {
            final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (final int[] offset : FALLBACK_OFFSETS) {
                cursor.set(pos.getX() + offset[0], pos.getY() + offset[1], pos.getZ() + offset[2]);
                if (!occludes(level, cursor)) {
                    neighbours.add(new int[]{level.getBrightness(LightLayer.BLOCK, cursor), level.getBrightness(LightLayer.SKY, cursor)});
                }
            }
        }
        final int[] resolved = LightFallback.resolve(block, sky, blocked, skyVisible, neighbours.toArray(new int[0][]));
        return LightTexture.pack(resolved[0], resolved[1]);
    }

    public static int level(Level level, double x, double y, double z) {
        if (level == null) {
            return 0;
        }
        final int packed = packed(level, x, y, z);
        return Math.max(LightTexture.block(packed), LightTexture.sky(packed) - level.getSkyDarken());
    }

    private static boolean lightReady(Level level, BlockPos pos) {
        try {
            //#if MC>=12001
            return level.getLightEngine().lightOnInSection(net.minecraft.core.SectionPos.of(pos));
            //#else
            //$$ return true;
            //#endif
        } catch (Exception e) {
            return true;
        }
    }

    private static boolean skyVisible(Level level, BlockPos pos) {
        try {
            return level.dimensionType().hasSkyLight() && level.canSeeSky(pos);
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean occludes(Level level, BlockPos pos) {
        try {
            return level.getBlockState(pos).isSolidRender(level, pos);
        } catch (Exception e) {
            return false;
        }
    }
}
