import cn.jstxjf_.rte.web.core.WebRoute;
import cn.jstxjf_.rte.web.core.WebRouter;

public class WebRouterTest {

    public static void main(String[] args) {
        final WebRoute root = WebRouter.match("/");
        check(root.kind() == WebRoute.Kind.STATIC && root.resource().equals("index.html"), "root serves index");
        check(WebRouter.match(null).kind() == WebRoute.Kind.REDIRECT, "missing trailing slash redirects");
        check(WebRouter.match("").resource().equals("index.html"), "empty path serves index");
        check(WebRouter.match("/api/info").kind() == WebRoute.Kind.INFO, "info route");
        final WebRoute rails = WebRouter.match("/api/minecraft:overworld/rails");
        check(rails.kind() == WebRoute.Kind.DATA, "rails is data");
        check(rails.dimension().equals("minecraft:overworld"), "dimension kept");
        check(rails.resource().equals("rails"), "rails resource");
        for (final String resource : new String[]{"stations", "platforms", "depots", "sidings", "routes"}) {
            check(WebRouter.match("/api/minecraft:overworld/" + resource).kind() == WebRoute.Kind.DATA, resource + " is data");
        }
        check(WebRouter.match("/api/minecraft:overworld/trains").kind() == WebRoute.Kind.NOT_FOUND, "unknown data resource");
        check(WebRouter.match("/api/minecraft:overworld").kind() == WebRoute.Kind.NOT_FOUND, "missing resource");
        final WebRoute script = WebRouter.match("/app.js");
        check(script.kind() == WebRoute.Kind.STATIC && script.resource().equals("app.js"), "static file");
        final WebRoute stream = WebRouter.match("/api/minecraft:overworld/stream");
        check(stream.kind() == WebRoute.Kind.STREAM && stream.dimension().equals("minecraft:overworld"), "stream route");
        final WebRoute tile = WebRouter.match("/tiles/minecraft:overworld/0/-3/5.png");
        check(tile.kind() == WebRoute.Kind.TILE && tile.dimension().equals("minecraft:overworld") && tile.resource().equals("0/-3/5"), "tile route");
        check(WebRouter.match("/tiles/minecraft:overworld/6/0/0.png").kind() == WebRoute.Kind.TILE, "highest level");
        check(WebRouter.match("/tiles/minecraft:overworld/7/0/0.png").kind() == WebRoute.Kind.NOT_FOUND, "level too high");
        check(WebRouter.match("/tiles/x/-1/0/0.png").kind() == WebRoute.Kind.NOT_FOUND, "negative level");
        check(WebRouter.match("/tiles/x/0/a/0.png").kind() == WebRoute.Kind.NOT_FOUND, "non numeric x");
        check(WebRouter.match("/tiles/x/0/0/0.jpg").kind() == WebRoute.Kind.NOT_FOUND, "wrong extension");
        check(WebRouter.match("/tiles/x/0/0/99999999999.png").kind() == WebRoute.Kind.NOT_FOUND, "out of int range");
        check(WebRouter.match("/tiles/x/0/0.png").kind() == WebRoute.Kind.NOT_FOUND, "missing coordinate");
        check(WebRouter.match("/api/session").kind() == WebRoute.Kind.SESSION, "session route");
        check(WebRouter.match("/api/login").kind() == WebRoute.Kind.LOGIN, "login route");
        check(WebRouter.match("/api/logout").kind() == WebRoute.Kind.LOGOUT, "logout route");
        check(WebRouter.match("/api/dispatch").kind() == WebRoute.Kind.DISPATCH, "dispatch route");
        check(WebRouter.match("/api/audit").kind() == WebRoute.Kind.AUDIT, "audit route");
        final WebRoute state = WebRouter.match("/api/minecraft:overworld/dispatch");
        check(state.kind() == WebRoute.Kind.DISPATCH_STATE && state.dimension().equals("minecraft:overworld"), "dispatch state route");
        check(WebRouter.match("/api/minecraft:overworld/search").kind() == WebRoute.Kind.SEARCH, "search route");
        check(WebRouter.match("/api/minecraft:overworld/history").kind() == WebRoute.Kind.HISTORY, "history route");
        check(WebRouter.match("/api/minecraft:overworld/players").kind() == WebRoute.Kind.PLAYERS, "players route");
        check(WebRouter.match("/api/minecraft:overworld/switches").kind() == WebRoute.Kind.SWITCHES, "switches route");
        check(WebRouter.match("/api//dispatch").kind() == WebRoute.Kind.NOT_FOUND, "empty dimension");
        System.out.println("WebRouterTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
