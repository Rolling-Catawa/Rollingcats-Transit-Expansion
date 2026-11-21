package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.util.AtomicFileWriter;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

public final class WebStorage {

    private static volatile MinecraftServer server;
    private static volatile Path root;

    private WebStorage() {
    }

    public static void onServerStarted(MinecraftServer started) {
        server = started;
        root = started.getWorldPath(LevelResource.ROOT).resolve("rte_webmap");
        WebAuthService.load();
        AuditService.load();
        DispatchService.load();
    }

    public static void onServerStopping() {
        DispatchService.save();
        WebAuthService.save();
        DispatchService.clear();
        AuditService.clear();
        server = null;
        root = null;
    }

    public static MinecraftServer server() {
        return server;
    }

    static String read(String name) {
        final Path base = root;
        if (base == null) {
            return null;
        }
        final Path file = base.resolve(name);
        try {
            return Files.isRegularFile(file) ? Files.readString(file) : null;
        } catch (Exception e) {
            RTE.LOGGER.warn("[WebMap] failed to read {}: {}", file, e.toString());
            return null;
        }
    }

    static List<String> readLines(String name) {
        final Path base = root;
        if (base == null) {
            return List.of();
        }
        final Path file = base.resolve(name);
        try {
            return Files.isRegularFile(file) ? Files.readAllLines(file) : List.of();
        } catch (Exception e) {
            RTE.LOGGER.warn("[WebMap] failed to read {}: {}", file, e.toString());
            return List.of();
        }
    }

    static void write(String name, String content) {
        final Path base = root;
        if (base == null) {
            return;
        }
        try {
            Files.createDirectories(base);
            AtomicFileWriter.writeString(base.resolve(name), content);
        } catch (Exception e) {
            RTE.LOGGER.warn("[WebMap] failed to write {}: {}", name, e.toString());
        }
    }

    static void append(String name, String line) {
        final Path base = root;
        if (base == null) {
            return;
        }
        try {
            Files.createDirectories(base);
            Files.writeString(base.resolve(name), line + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception e) {
            RTE.LOGGER.warn("[WebMap] failed to append {}: {}", name, e.toString());
        }
    }
}
