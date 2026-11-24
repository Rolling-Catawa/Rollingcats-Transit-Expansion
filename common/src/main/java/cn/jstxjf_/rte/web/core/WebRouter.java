package cn.jstxjf_.rte.web.core;

import java.util.Map;
import java.util.Set;

public final class WebRouter {

    public static final Set<String> DATA_RESOURCES = Set.of("rails", "stations", "platforms", "depots", "sidings", "routes");
    private static final Map<String, WebRoute.Kind> GLOBAL_ROUTES = Map.of("api/info", WebRoute.Kind.INFO, "api/session", WebRoute.Kind.SESSION,
        "api/login", WebRoute.Kind.LOGIN, "api/logout", WebRoute.Kind.LOGOUT, "api/dispatch", WebRoute.Kind.DISPATCH, "api/audit", WebRoute.Kind.AUDIT);
    private static final Map<String, WebRoute.Kind> DIMENSION_ROUTES = Map.of("dispatch", WebRoute.Kind.DISPATCH_STATE, "search", WebRoute.Kind.SEARCH,
        "history", WebRoute.Kind.HISTORY, "players", WebRoute.Kind.PLAYERS, "switches", WebRoute.Kind.SWITCHES);

    private WebRouter() {
    }

    private static WebRoute tile(String path) {
        final String[] parts = path.split("/", -1);
        if (parts.length != 4 || parts[0].isEmpty() || !parts[3].endsWith(".png")) {
            return WebRoute.notFound();
        }
        try {
            final int level = Integer.parseInt(parts[1]);
            final int x = Integer.parseInt(parts[2]);
            final int z = Integer.parseInt(parts[3].substring(0, parts[3].length() - 4));
            if (level < 0 || level > TileMath.MAX_LEVEL) {
                return WebRoute.notFound();
            }
            return new WebRoute(WebRoute.Kind.TILE, parts[0], level + "/" + x + "/" + z);
        } catch (NumberFormatException e) {
            return WebRoute.notFound();
        }
    }

    public static WebRoute match(String pathInfo) {
        if (pathInfo == null) {
            return new WebRoute(WebRoute.Kind.REDIRECT, "", "");
        }
        if (pathInfo.isEmpty() || pathInfo.equals("/")) {
            return WebRoute.staticFile("index.html");
        }
        final String path = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        final WebRoute.Kind global = GLOBAL_ROUTES.get(path);
        if (global != null) {
            return new WebRoute(global, "", "");
        }
        if (path.startsWith("tiles/")) {
            return tile(path.substring(6));
        }
        if (path.startsWith("api/")) {
            final String[] parts = path.substring(4).split("/", -1);
            if (parts.length == 2 && !parts[0].isEmpty() && parts[1].equals("stream")) {
                return new WebRoute(WebRoute.Kind.STREAM, parts[0], "stream");
            }
            if (parts.length == 2 && !parts[0].isEmpty() && DATA_RESOURCES.contains(parts[1])) {
                return new WebRoute(WebRoute.Kind.DATA, parts[0], parts[1]);
            }
            final WebRoute.Kind dimensional = parts.length == 2 && !parts[0].isEmpty() ? DIMENSION_ROUTES.get(parts[1]) : null;
            if (dimensional != null) {
                return new WebRoute(dimensional, parts[0], parts[1]);
            }
            return WebRoute.notFound();
        }
        return WebRoute.staticFile(path);
    }
}
