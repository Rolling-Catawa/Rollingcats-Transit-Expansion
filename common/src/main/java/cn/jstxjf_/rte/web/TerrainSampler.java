package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.web.core.TerrainShading;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

public final class TerrainSampler {

    private static final int MAX_SKIP = 64;
    private static final int MAX_WATER_DEPTH = 64;

    private TerrainSampler() {
    }

    public static int[] sampleChunk(ServerLevel level, LevelChunk chunk) {
        final int chunkX = chunk.getPos().x;
        final int chunkZ = chunk.getPos().z;
        final int[] heights = new int[16 * 17];
        final int[] colors = new int[16 * 16];
        final int[] depths = new int[16 * 16];
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        final LevelChunk north = level.getChunkSource().getChunkNow(chunkX, chunkZ - 1);
        for (int x = 0; x < 16; x++) {
            heights[x] = north == null ? Integer.MIN_VALUE : surface(level, north, x, 15, cursor, null);
        }
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                final int[] result = new int[2];
                heights[(z + 1) * 16 + x] = surface(level, chunk, x, z, cursor, result);
                colors[z * 16 + x] = result[0];
                depths[z * 16 + x] = result[1];
            }
        }
        final int[] output = new int[16 * 16];
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                final int height = heights[(z + 1) * 16 + x];
                final int northHeight = heights[z * 16 + x] == Integer.MIN_VALUE ? height : heights[z * 16 + x];
                output[z * 16 + x] = TerrainShading.shade(colors[z * 16 + x], height, northHeight, depths[z * 16 + x], chunkX * 16 + x, chunkZ * 16 + z);
            }
        }
        return output;
    }

    private static int surface(ServerLevel level, LevelChunk chunk, int localX, int localZ, BlockPos.MutableBlockPos cursor, int[] result) {
        final int worldX = chunk.getPos().x * 16 + localX;
        final int worldZ = chunk.getPos().z * 16 + localZ;
        final int minY = level.getMinBuildHeight();
        int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, localX, localZ);
        int color = 0;
        for (int skipped = 0; y >= minY && skipped < MAX_SKIP; y--, skipped++) {
            cursor.set(worldX, y, worldZ);
            final BlockState state = chunk.getBlockState(cursor);
            color = state.getMapColor(level, cursor).col;
            if (color != 0) {
                break;
            }
        }
        if (result != null) {
            result[0] = color;
            int depth = 0;
            cursor.set(worldX, y, worldZ);
            if (!chunk.getBlockState(cursor).getFluidState().isEmpty()) {
                for (int below = y; below >= minY && depth < MAX_WATER_DEPTH; below--) {
                    cursor.set(worldX, below, worldZ);
                    if (chunk.getBlockState(cursor).getFluidState().isEmpty()) {
                        break;
                    }
                    depth++;
                }
            }
            result[1] = depth;
        }
        return y;
    }
}
