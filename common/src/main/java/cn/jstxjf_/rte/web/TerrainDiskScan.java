package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.util.AtomicFileWriter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.mtr.libraries.com.google.gson.JsonParser;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

final class TerrainDiskScan {

    private static final Pattern REGION_NAME = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");
    private static final long RESCAN_INTERVAL_MS = 60_000;

    private final Path regionDirectory;
    private final Path stateFile;
    private final Map<String, Long> completed = new HashMap<>();
    private final ArrayDeque<Path> pendingRegions = new ArrayDeque<>();
    private final ArrayDeque<Long> pendingChunks = new ArrayDeque<>();
    private Path currentRegion;
    private long currentModified;
    private long lastListing;
    private boolean dirty;

    TerrainDiskScan(ServerLevel level, Path stateFile) {
        final Path root = level.getServer().getWorldPath(LevelResource.ROOT);
        regionDirectory = DimensionType.getStorageFolder(level.dimension(), root).resolve("region");
        this.stateFile = stateFile;
        load();
    }

    long next(ServerLevel level) {
        while (true) {
            if (!pendingChunks.isEmpty()) {
                return pendingChunks.poll();
            }
            if (currentRegion != null) {
                completed.put(currentRegion.getFileName().toString(), currentModified);
                dirty = true;
                currentRegion = null;
            }
            if (pendingRegions.isEmpty() && !list(level)) {
                return Long.MIN_VALUE;
            }
            final Path region = pendingRegions.poll();
            if (region != null) {
                openRegion(region);
            }
        }
    }

    void save() {
        if (!dirty) {
            return;
        }
        dirty = false;
        final JsonObject root = new JsonObject();
        completed.forEach(root::addProperty);
        try {
            Files.createDirectories(stateFile.getParent());
            AtomicFileWriter.writeString(stateFile, root.toString());
        } catch (Exception e) {
            RTE.LOGGER.debug("[WebMap] failed to save terrain scan state", e);
        }
    }

    private boolean list(ServerLevel level) {
        final long now = System.currentTimeMillis();
        if (now - lastListing < RESCAN_INTERVAL_MS || !Files.isDirectory(regionDirectory)) {
            return false;
        }
        lastListing = now;
        final List<Path> candidates = new ArrayList<>();
        try (Stream<Path> files = Files.list(regionDirectory)) {
            files.forEach(file -> {
                final Matcher matcher = REGION_NAME.matcher(file.getFileName().toString());
                if (!matcher.matches()) {
                    return;
                }
                try {
                    final Long done = completed.get(file.getFileName().toString());
                    if (done == null || Files.getLastModifiedTime(file).toMillis() > done) {
                        candidates.add(file);
                    }
                } catch (IOException ignored) {
                }
            });
        } catch (IOException e) {
            RTE.LOGGER.debug("[WebMap] failed to list regions", e);
            return false;
        }
        final double spawnX = level.getSharedSpawnPos().getX() / 512.0;
        final double spawnZ = level.getSharedSpawnPos().getZ() / 512.0;
        candidates.sort(Comparator.comparingDouble(file -> {
            final Matcher matcher = REGION_NAME.matcher(file.getFileName().toString());
            matcher.matches();
            return Math.hypot(Integer.parseInt(matcher.group(1)) + 0.5 - spawnX, Integer.parseInt(matcher.group(2)) + 0.5 - spawnZ);
        }));
        pendingRegions.addAll(candidates);
        return !pendingRegions.isEmpty();
    }

    private void openRegion(Path region) {
        final Matcher matcher = REGION_NAME.matcher(region.getFileName().toString());
        if (!matcher.matches()) {
            return;
        }
        final int regionX = Integer.parseInt(matcher.group(1));
        final int regionZ = Integer.parseInt(matcher.group(2));
        try {
            currentModified = Files.getLastModifiedTime(region).toMillis();
            for (final int index : savedChunkIndices(region)) {
                pendingChunks.add(TerrainService.chunkKey(regionX * 32 + (index & 31), regionZ * 32 + (index >> 5)));
            }
            currentRegion = region;
        } catch (IOException e) {
            RTE.LOGGER.debug("[WebMap] unreadable region {}", region, e);
        }
    }

    static List<Integer> savedChunkIndices(Path region) throws IOException {
        final List<Integer> indices = new ArrayList<>();
        try (RandomAccessFile file = new RandomAccessFile(region.toFile(), "r")) {
            if (file.length() < 4096) {
                return indices;
            }
            final byte[] header = new byte[4096];
            file.readFully(header);
            for (int i = 0; i < 1024; i++) {
                final int offset = (header[i * 4] & 0xFF) << 16 | (header[i * 4 + 1] & 0xFF) << 8 | header[i * 4 + 2] & 0xFF;
                if (offset >= 2 && header[i * 4 + 3] != 0) {
                    indices.add(i);
                }
            }
        }
        return indices;
    }

    private void load() {
        if (!Files.isRegularFile(stateFile)) {
            return;
        }
        try {
            final JsonObject root = JsonParser.parseString(Files.readString(stateFile)).getAsJsonObject();
            root.entrySet().forEach(entry -> completed.put(entry.getKey(), entry.getValue().getAsLong()));
        } catch (Exception e) {
            RTE.LOGGER.debug("[WebMap] ignoring terrain scan state", e);
        }
    }
}
