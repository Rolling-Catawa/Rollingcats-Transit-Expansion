package cn.jstxjf_.rte.web.core;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class StaticFiles {

    public static final String ROOT = "assets/rte/web/";
    private static final int MAX_DECODE_PASSES = 4;
    private static final Map<String, String> TYPES = Map.of(
        "html", "text/html; charset=utf-8",
        "js", "text/javascript; charset=utf-8",
        "mjs", "text/javascript; charset=utf-8",
        "css", "text/css; charset=utf-8",
        "json", "application/json; charset=utf-8",
        "png", "image/png",
        "svg", "image/svg+xml"
    );

    private StaticFiles() {
    }

    public static Optional<String> resolve(String resource) {
        if (resource == null || resource.isEmpty() || !isSafe(resource)) {
            return Optional.empty();
        }
        String decoded = resource;
        for (int i = 0; i < MAX_DECODE_PASSES; i++) {
            final String next;
            try {
                next = URLDecoder.decode(decoded, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
            if (!isSafe(next)) {
                return Optional.empty();
            }
            if (next.equals(decoded)) {
                return Optional.of(ROOT + resource);
            }
            decoded = next;
        }
        return Optional.empty();
    }

    public static String contentType(String resource) {
        final int dot = resource.lastIndexOf('.');
        final String extension = dot < 0 ? "" : resource.substring(dot + 1).toLowerCase(Locale.ROOT);
        return TYPES.getOrDefault(extension, "application/octet-stream");
    }

    private static boolean isSafe(String path) {
        if (path.isEmpty() || path.startsWith("/") || path.indexOf('\\') >= 0 || path.indexOf(':') >= 0) {
            return false;
        }
        for (final String segment : path.split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                return false;
            }
        }
        return true;
    }
}
