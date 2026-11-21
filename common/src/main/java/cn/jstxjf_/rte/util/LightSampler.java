package cn.jstxjf_.rte.util;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

public final class LightSampler {

    private static final int[][] FALLBACK_OFFSETS = {
        {0, 1, 0}, {0, 2, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}
    };

    private LightSampler() {
    }

    public static int packed(Level level, double x, double y, double z) {
        return packed(level, cn.jstxjf_.rte.compat.McCompat.blockPos(x, y, z));
    }

    public static int packed(Level level, BlockPos pos) {
        if (level == null) {
            return 0;
        }
        final int block = level.getBrightness(LightLayer.BLOCK, pos);
        final int sky = level.getBrightness(LightLayer.SKY, pos);
        final boolean blocked = occludes(level, pos);
        if (!LightFallback.needsFallback(block, sky, blocked)) {
            return LightTexture.pack(block, sky);
        }
        final java.util.List<int[]> neighbours = new java.util.ArrayList<>(FALLBACK_OFFSETS.length);
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (final int[] offset : FALLBACK_OFFSETS) {
            cursor.set(pos.getX() + offset[0], pos.getY() + offset[1], pos.getZ() + offset[2]);
            if (!occludes(level, cursor)) {
                neighbours.add(new int[]{level.getBrightness(LightLayer.BLOCK, cursor), level.getBrightness(LightLayer.SKY, cursor)});
            }
        }
        final int[] resolved = LightFallback.resolve(block, sky, blocked, neighbours.toArray(new int[0][]));
        return LightTexture.pack(resolved[0], resolved[1]);
    }

    public static int level(Level level, double x, double y, double z) {
        if (level == null) {
            return 0;
        }
        final int packed = packed(level, x, y, z);
        return Math.max(LightTexture.block(packed), LightTexture.sky(packed) - level.getSkyDarken());
    }

    private static boolean occludes(Level level, BlockPos pos) {
        try {
            return level.getBlockState(pos).isSolidRender(level, pos);
        } catch (Exception e) {
            return false;
        }
    }
}
