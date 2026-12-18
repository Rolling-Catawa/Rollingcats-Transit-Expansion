package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.web.core.TileImages;
import cn.jstxjf_.rte.web.core.TileMath;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class TerrainService {

    private static final int MAX_BUFFERS = 64;
    private static final long FLUSH_INTERVAL_MS = 2000;
    private static final double MAX_SCAN_TICK_MS = 40;
    private static final Map<String, DimensionState> STATES = new HashMap<>();
    private static volatile Path root;
    private static ScheduledExecutorService writer;

    private TerrainService() {
    }

    public static Path tileFile(String dimension, int level, int x, int z) {
        final Path base = root;
        if (base == null) {
            return null;
        }
        return base.resolve(dimension.replace(':', '_')).resolve(Integer.toString(level)).resolve(x + "_" + z + ".png");
    }

    public static void tick(ServerLevel level) {
        if (!WebSnapshotService.isMounted() || !cn.jstxjf_.rte.RTEConfig.webMapEnabled || !cn.jstxjf_.rte.RTEConfig.webMapTerrain) {
            return;
        }
        if (root == null) {
            root = level.getServer().getWorldPath(LevelResource.ROOT).resolve("rte_webmap").resolve("tiles");
        }
        if (!WebSnapshotService.isActive()) {
            return;
        }
        startWriter();
        final String dimension = WebSnapshotService.dimensionKey(level);
        final DimensionState state;
        synchronized (TerrainService.class) {
            state = STATES.computeIfAbsent(dimension, DimensionState::new);
        }
        if (state.queue.isEmpty()) {
            refill(level, state);
        }
        final int budget = Math.max(1, cn.jstxjf_.rte.RTEConfig.terrainChunksPerTick);
        for (int i = 0; i < budget && !state.queue.isEmpty(); i++) {
            final long key = state.queue.poll();
            sample(level, state, level.getChunkSource().getChunkNow((int) (key >> 32), (int) key), key);
        }
        final int scanBudget = cn.jstxjf_.rte.RTEConfig.terrainScanChunksPerTick;
        if (scanBudget <= 0 || level.dimensionType().hasCeiling() || averageTickMillis(level) > MAX_SCAN_TICK_MS) {
            return;
        }
        if (state.scan == null) {
            state.scan = new TerrainDiskScan(level, root.getParent().resolve("scan").resolve(dimension.replace(':', '_') + ".json"));
        }
        for (int i = 0; i < scanBudget; i++) {
            final long key = state.scan.next(level);
            if (key == Long.MIN_VALUE) {
                break;
            }
            if (state.chunkHashes.containsKey(key)) {
                continue;
            }
            sample(level, state, loadSavedChunk(level, (int) (key >> 32), (int) key), key);
        }
        state.scan.save();
    }

    private static double averageTickMillis(ServerLevel level) {
        //#if MC>=12004
        return level.getServer().getAverageTickTimeNanos() / 1_000_000.0;
        //#else
        return level.getServer().getAverageTickTime();
        //#endif
    }

    private static void sample(ServerLevel level, DimensionState state, LevelChunk chunk, long key) {
        if (chunk == null) {
            return;
        }
        try {
            final int[] colors = TerrainSampler.sampleChunk(level, chunk);
            final int hash = Arrays.hashCode(colors);
            final Integer previous = state.chunkHashes.put(key, hash);
            if (previous == null || previous != hash) {
                write(state, chunk.getPos().x, chunk.getPos().z, colors);
            }
        } catch (Exception e) {
            RTE.LOGGER.debug("[WebMap] terrain sample failed", e);
        }
    }

    private static LevelChunk loadSavedChunk(ServerLevel level, int x, int z) {
        try {
            final LevelChunk loaded = level.getChunkSource().getChunkNow(x, z);
            if (loaded != null) {
                return loaded;
            }
            final net.minecraft.world.level.chunk.ChunkAccess access = level.getChunkSource().getChunk(x, z, EMPTY_STATUS, true);
            if (access == null || !isFull(access)) {
                return null;
            }
            return level.getChunkSource().getChunk(x, z, FULL_STATUS, true) instanceof LevelChunk chunk ? chunk : null;
        } catch (Exception e) {
            RTE.LOGGER.debug("[WebMap] failed to load saved chunk {} {}", x, z, e);
            return null;
        }
    }

    //#if MC>=12101
    //$$ private static final net.minecraft.world.level.chunk.status.ChunkStatus EMPTY_STATUS = net.minecraft.world.level.chunk.status.ChunkStatus.EMPTY;
    //$$ private static final net.minecraft.world.level.chunk.status.ChunkStatus FULL_STATUS = net.minecraft.world.level.chunk.status.ChunkStatus.FULL;

    //$$ private static boolean isFull(net.minecraft.world.level.chunk.ChunkAccess access) {
        //$$ return access.getPersistedStatus().isOrAfter(FULL_STATUS);
    //$$ }
    //#else
    private static final net.minecraft.world.level.chunk.ChunkStatus EMPTY_STATUS = net.minecraft.world.level.chunk.ChunkStatus.EMPTY;
    private static final net.minecraft.world.level.chunk.ChunkStatus FULL_STATUS = net.minecraft.world.level.chunk.ChunkStatus.FULL;

    private static boolean isFull(net.minecraft.world.level.chunk.ChunkAccess access) {
        return access.getStatus().isOrAfter(FULL_STATUS);
    }
    //#endif

    public static synchronized void shutdown() {
        if (writer != null) {
            writer.shutdownNow();
            writer = null;
        }
        flush();
        STATES.clear();
        root = null;
    }

    private static synchronized void startWriter() {
        if (writer != null) {
            return;
        }
        writer = Executors.newSingleThreadScheduledExecutor(runnable -> {
            final Thread thread = new Thread(runnable, "RTE-WebMap-Terrain");
            thread.setDaemon(true);
            return thread;
        });
        writer.scheduleWithFixedDelay(TerrainService::flush, FLUSH_INTERVAL_MS, FLUSH_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    private static void refill(ServerLevel level, DimensionState state) {
        final int radius = level.getServer().getPlayerList().getViewDistance();
        final Set<Long> positions = new LinkedHashSet<>();
        for (final ServerPlayer player : level.players()) {
            final int centerX = player.chunkPosition().x;
            final int centerZ = player.chunkPosition().z;
            for (int ring = 0; ring <= radius; ring++) {
                for (int dx = -ring; dx <= ring; dx++) {
                    for (int dz = -ring; dz <= ring; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == ring) {
                            positions.add(chunkKey(centerX + dx, centerZ + dz));
                        }
                    }
                }
            }
        }
        state.queue.addAll(positions);
    }

    private static void write(DimensionState state, int chunkX, int chunkZ, int[] colors) {
        final int blockX = chunkX * 16;
        final int blockZ = chunkZ * 16;
        final int tileX = TileMath.tileOf(blockX, 0);
        final int tileZ = TileMath.tileOf(blockZ, 0);
        final long tileKey = chunkKey(tileX, tileZ);
        synchronized (state) {
            TileBuffer buffer = state.buffers.get(tileKey);
            if (buffer == null) {
                buffer = new TileBuffer(load(state.dimension, tileX, tileZ));
                state.buffers.put(tileKey, buffer);
                evict(state);
            }
            final int offsetX = TileMath.pixelOf(blockX);
            final int offsetZ = TileMath.pixelOf(blockZ);
            for (int z = 0; z < 16; z++) {
                System.arraycopy(colors, z * 16, buffer.pixels, (offsetZ + z) * TileMath.TILE_SIZE + offsetX, 16);
            }
            buffer.dirty = true;
        }
    }

    private static void evict(DimensionState state) {
        if (state.buffers.size() <= MAX_BUFFERS) {
            return;
        }
        final var iterator = state.buffers.entrySet().iterator();
        while (iterator.hasNext() && state.buffers.size() > MAX_BUFFERS) {
            if (!iterator.next().getValue().dirty) {
                iterator.remove();
            }
        }
    }

    private static int[] load(String dimension, int tileX, int tileZ) {
        final Path file = tileFile(dimension, 0, tileX, tileZ);
        if (file != null && Files.isRegularFile(file)) {
            try {
                return TileImages.decodePng(Files.readAllBytes(file));
            } catch (IOException e) {
                RTE.LOGGER.debug("[WebMap] unreadable tile {}", file, e);
            }
        }
        return new int[TileMath.TILE_SIZE * TileMath.TILE_SIZE];
    }

    private static void flush() {
        final List<DimensionState> states;
        synchronized (TerrainService.class) {
            states = new ArrayList<>(STATES.values());
        }
        for (final DimensionState state : states) {
            final Map<Long, int[]> dirty = new HashMap<>();
            synchronized (state) {
                state.buffers.forEach((key, buffer) -> {
                    if (buffer.dirty) {
                        dirty.put(key, buffer.pixels.clone());
                        buffer.dirty = false;
                    }
                });
            }
            Set<Long> changed = new HashSet<>();
            for (final Map.Entry<Long, int[]> entry : dirty.entrySet()) {
                final int x = (int) (entry.getKey() >> 32);
                final int z = (int) (long) entry.getKey();
                if (save(state.dimension, 0, x, z, entry.getValue())) {
                    changed.add(entry.getKey());
                }
            }
            for (int level = 1; level <= TileMath.MAX_LEVEL && !changed.isEmpty(); level++) {
                final Set<Long> parents = new HashSet<>();
                for (final long key : changed) {
                    parents.add(chunkKey(TileMath.parent((int) (key >> 32)), TileMath.parent((int) key)));
                }
                changed = new HashSet<>();
                for (final long parent : parents) {
                    final int px = (int) (parent >> 32);
                    final int pz = (int) parent;
                    final int[] merged = TileImages.downsample(read(state.dimension, level - 1, px * 2, pz * 2), read(state.dimension, level - 1, px * 2 + 1, pz * 2),
                        read(state.dimension, level - 1, px * 2, pz * 2 + 1), read(state.dimension, level - 1, px * 2 + 1, pz * 2 + 1));
                    if (save(state.dimension, level, px, pz, merged)) {
                        changed.add(parent);
                    }
                }
            }
        }
    }

    private static int[] read(String dimension, int level, int x, int z) {
        final Path file = tileFile(dimension, level, x, z);
        if (file == null || !Files.isRegularFile(file)) {
            return null;
        }
        try {
            return TileImages.decodePng(Files.readAllBytes(file));
        } catch (IOException e) {
            return null;
        }
    }

    private static boolean save(String dimension, int level, int x, int z, int[] pixels) {
        final Path file = tileFile(dimension, level, x, z);
        if (file == null) {
            return false;
        }
        try {
            Files.createDirectories(file.getParent());
            final Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(temporary, TileImages.encodePng(pixels));
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            return true;
        } catch (Exception e) {
            RTE.LOGGER.warn("[WebMap] failed to write terrain tile {}: {}", file, e.toString());
            return false;
        }
    }

    static long chunkKey(int x, int z) {
        return (long) x << 32 | (z & 0xFFFFFFFFL);
    }

    private static final class DimensionState {

        private final String dimension;
        private final ArrayDeque<Long> queue = new ArrayDeque<>();
        private final Map<Long, Integer> chunkHashes = new HashMap<>();
        private final LinkedHashMap<Long, TileBuffer> buffers = new LinkedHashMap<>(16, 0.75f, true);
        private TerrainDiskScan scan;

        private DimensionState(String dimension) {
            this.dimension = dimension;
        }
    }

    private static final class TileBuffer {

        private final int[] pixels;
        private boolean dirty;

        private TileBuffer(int[] pixels) {
            this.pixels = pixels;
        }
    }
}
