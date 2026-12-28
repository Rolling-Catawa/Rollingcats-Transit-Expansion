package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.BuildConfig;
import cn.jstxjf_.rte.RTEConfig;
import cn.jstxjf_.rte.web.core.AlertTracker;
import cn.jstxjf_.rte.web.core.AuditLog;
import cn.jstxjf_.rte.web.core.BoundingBox;
import cn.jstxjf_.rte.web.core.DispatchCommand;
import cn.jstxjf_.rte.web.core.DispatchState;
import cn.jstxjf_.rte.web.core.MapJson;
import cn.jstxjf_.rte.web.core.MapSearch;
import cn.jstxjf_.rte.web.core.TrainSnapshot;
import cn.jstxjf_.rte.web.core.WebAuthStore;
import org.mtr.core.tool.Utilities;
import org.mtr.libraries.com.google.gson.JsonArray;
import org.mtr.libraries.com.google.gson.JsonElement;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.mtr.libraries.com.google.gson.JsonParser;
//#if MC>=12101
//$$ import org.mtr.libraries.jakarta.servlet.http.Cookie;
//$$ import org.mtr.libraries.jakarta.servlet.http.HttpServletRequest;
//$$ import org.mtr.libraries.jakarta.servlet.http.HttpServletResponse;
//#else
import org.mtr.libraries.javax.servlet.http.Cookie;
import org.mtr.libraries.javax.servlet.http.HttpServletRequest;
import org.mtr.libraries.javax.servlet.http.HttpServletResponse;
//#endif

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class WebEndpoints {

    private WebEndpoints() {
    }

    static void info(HttpServletResponse response) throws IOException {
        final JsonObject info = new JsonObject();
        info.addProperty("api", 1);
        info.addProperty("mod", BuildConfig.MOD_VERSION);
        info.addProperty("minecraft", net.minecraft.SharedConstants.getCurrentVersion().getName());
        final cn.jstxjf_.rte.web.core.SnapshotStore store = WebSnapshotService.store();
        final org.mtr.libraries.com.google.gson.JsonArray dimensions = new org.mtr.libraries.com.google.gson.JsonArray();
        boolean ready = false;
        for (final String dimension : store.dimensions()) {
            dimensions.add(dimension);
            ready |= store.get(dimension).version() > 0;
        }
        info.addProperty("ready", ready);
        info.addProperty("streams", TrainStreamHub.subscriberCount());
        info.add("dimensions", dimensions);
        final JsonObject features = new JsonObject();
        features.addProperty("rails", true);
        features.addProperty("areas", true);
        features.addProperty("trains", true);
        features.addProperty("terrain", cn.jstxjf_.rte.RTEConfig.webMapTerrain);
        features.addProperty("dispatch", true);
        features.addProperty("players", cn.jstxjf_.rte.RTEConfig.webMapShowPlayers);
        features.addProperty("history", true);
        features.addProperty("search", true);
        info.add("features", features);
        info.addProperty("requireLogin", cn.jstxjf_.rte.RTEConfig.webMapRequireLogin);
        info.addProperty("tileSize", cn.jstxjf_.rte.web.core.TileMath.TILE_SIZE);
        info.addProperty("maxLevel", cn.jstxjf_.rte.web.core.TileMath.MAX_LEVEL);
        writeJson(response, HttpServletResponse.SC_OK, info.toString());
    }

    static void data(String dimension, String resource, HttpServletRequest request, HttpServletResponse response) throws IOException {
        final cn.jstxjf_.rte.web.core.MapSnapshot snapshot = WebSnapshotService.store().get(dimension);
        if (!resource.equals("rails")) {
            writeJson(response, HttpServletResponse.SC_OK, cn.jstxjf_.rte.web.core.MapJson.areas(snapshot, resource));
            return;
        }
        final java.util.Optional<cn.jstxjf_.rte.web.core.BoundingBox> box = cn.jstxjf_.rte.web.core.BoundingBox.parse(request.getParameter("bbox"));
        if (box.isEmpty()) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST, cn.jstxjf_.rte.web.core.MapJson.error("bad_bbox"));
            return;
        }
        final String lodText = request.getParameter("lod");
        final int lod;
        try {
            lod = lodText == null ? 0 : Integer.parseInt(lodText);
        } catch (NumberFormatException e) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST, cn.jstxjf_.rte.web.core.MapJson.error("bad_lod"));
            return;
        }
        if (lod < 0 || lod >= cn.jstxjf_.rte.web.core.MapSnapshot.LOD_COUNT) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST, cn.jstxjf_.rte.web.core.MapJson.error("bad_lod"));
            return;
        }
        if (!box.get().fitsLod(lod)) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST, cn.jstxjf_.rte.web.core.MapJson.error("bbox_too_large"));
            return;
        }
        final String etag = "\"" + snapshot.version() + "-" + lod + "-" + Integer.toHexString(box.get().hashCode()) + "\"";
        response.setHeader("ETag", etag);
        if (etag.equals(request.getHeader("If-None-Match"))) {
            response.setStatus(HttpServletResponse.SC_NOT_MODIFIED);
            return;
        }
        writeJson(response, HttpServletResponse.SC_OK, cn.jstxjf_.rte.web.core.MapJson.rails(snapshot, box.get(), lod));
    }

    static void tile(String dimension, String resource, HttpServletRequest request, HttpServletResponse response) throws IOException {
        final String[] parts = resource.split("/");
        if (!WebSnapshotService.store().dimensions().contains(dimension)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        final java.nio.file.Path file = TerrainService.tileFile(dimension, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        if (file == null || !java.nio.file.Files.isRegularFile(file)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        final byte[] data = java.nio.file.Files.readAllBytes(file);
        final String etag = "\"" + java.nio.file.Files.getLastModifiedTime(file).toMillis() + "-" + data.length + "\"";
        response.setHeader("ETag", etag);
        response.setHeader("Cache-Control", "no-cache");
        if (etag.equals(request.getHeader("If-None-Match"))) {
            response.setStatus(HttpServletResponse.SC_NOT_MODIFIED);
            return;
        }
        response.setContentType("image/png");
        response.getOutputStream().write(data);
    }

    static void stream(String dimension, HttpServletRequest request, HttpServletResponse response) throws IOException {
        final java.util.Optional<cn.jstxjf_.rte.web.core.BoundingBox> box = cn.jstxjf_.rte.web.core.BoundingBox.parse(request.getParameter("bbox"));
        if (box.isEmpty() || !box.get().fitsLod(cn.jstxjf_.rte.web.core.MapSnapshot.LOD_COUNT - 1)) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST, cn.jstxjf_.rte.web.core.MapJson.error("bad_bbox"));
            return;
        }
        if (!TrainStreamHub.subscribe(dimension, box.get(), request, response)) {
            writeJson(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, cn.jstxjf_.rte.web.core.MapJson.error("too_many_streams"));
        }
    }

    static WebAuthStore.Session session(HttpServletRequest request) {
        final String token = token(request);
        return token == null ? null : WebAuthService.find(token).orElse(null);
    }

    private static String token(HttpServletRequest request) {
        final Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (final Cookie cookie : cookies) {
                if (WebAuthService.COOKIE.equals(cookie.getName()) && !cookie.getValue().isEmpty()) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    static void sessionInfo(WebAuthStore.Session session, HttpServletResponse response) throws IOException {
        final JsonObject root = new JsonObject();
        root.addProperty("loggedIn", session != null);
        root.addProperty("requireLogin", RTEConfig.webMapRequireLogin);
        root.addProperty("canDispatch", session != null && WebAuthService.canDispatch(session));
        if (session != null) {
            root.addProperty("name", session.name());
            root.addProperty("uuid", session.uuid());
            root.addProperty("expires", session.expiresAt());
        }
        writeJson(response, HttpServletResponse.SC_OK, root.toString());
    }

    static void login(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!WebAuthService.LOGIN_LIMITER.tryAcquire(String.valueOf(request.getRemoteAddr()), System.currentTimeMillis())) {
            writeJson(response, 429, MapJson.error("rate_limited"));
            return;
        }
        String code = null;
        try {
            final JsonElement body = JsonParser.parseString(readBody(request));
            if (body.isJsonObject() && body.getAsJsonObject().has("code") && body.getAsJsonObject().get("code").isJsonPrimitive()) {
                code = body.getAsJsonObject().get("code").getAsString();
            }
        } catch (Exception ignored) {
        }
        final Optional<WebAuthStore.Issued> issued = WebAuthService.redeem(code);
        if (issued.isEmpty()) {
            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, MapJson.error("invalid_code"));
            return;
        }
        setCookie(response, issued.get().token(), WebAuthStore.SESSION_TTL_MS / 1000);
        sessionInfo(issued.get().session(), response);
    }

    static void logout(HttpServletRequest request, HttpServletResponse response) throws IOException {
        final String token = token(request);
        if (token != null) {
            WebAuthService.logout(token);
        }
        setCookie(response, "", 0);
        final JsonObject root = new JsonObject();
        root.addProperty("loggedIn", false);
        writeJson(response, HttpServletResponse.SC_OK, root.toString());
    }

    static void dispatch(WebAuthStore.Session session, HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!requireDispatcher(session, response)) {
            return;
        }
        if (!WebAuthService.DISPATCH_LIMITER.tryAcquire(session.uuid(), System.currentTimeMillis())) {
            writeJson(response, 429, MapJson.error("rate_limited"));
            return;
        }
        final DispatchCommand.Result parsed = DispatchCommand.parse(readBody(request));
        if (!parsed.ok()) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST, MapJson.error(parsed.error()));
            return;
        }
        final CompletableFuture<DispatchService.Outcome> future = DispatchService.submit(parsed.command(), session);
        final JsonObject root = new JsonObject();
        root.addProperty("action", parsed.command().action().key());
        try {
            final DispatchService.Outcome outcome = future.get(5, TimeUnit.SECONDS);
            root.addProperty("success", outcome.success());
            root.addProperty("result", outcome.result());
            if (outcome.data() != null) {
                root.add("data", JsonParser.parseString(outcome.data()));
            }
            writeJson(response, outcome.success() ? HttpServletResponse.SC_OK : HttpServletResponse.SC_CONFLICT, root.toString());
        } catch (TimeoutException e) {
            root.addProperty("success", false);
            root.addProperty("result", "pending");
            writeJson(response, HttpServletResponse.SC_ACCEPTED, root.toString());
        } catch (Exception e) {
            root.addProperty("success", false);
            root.addProperty("result", "error");
            writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, root.toString());
        }
    }

    static void audit(WebAuthStore.Session session, HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!requireDispatcher(session, response)) {
            return;
        }
        int limit = 100;
        try {
            limit = Math.max(1, Math.min(AuditService.CAPACITY, Integer.parseInt(request.getParameter("limit"))));
        } catch (Exception ignored) {
        }
        writeJson(response, HttpServletResponse.SC_OK, AuditLog.toJson(AuditService.recent(limit)));
    }

    static void dispatchState(WebAuthStore.Session session, String dimension, HttpServletResponse response) throws IOException {
        if (!requireDispatcher(session, response)) {
            return;
        }
        final DispatchState state = DispatchService.STATE;
        final long now = System.currentTimeMillis();
        final JsonObject root = new JsonObject();
        root.addProperty("version", state.version());
        root.addProperty("now", now);
        final JsonArray holds = new JsonArray();
        final Map<String, Long> holdsSince = new HashMap<>();
        state.holds().forEach((vehicle, hold) -> {
            final String id = Utilities.numberToPaddedHexString(vehicle);
            final JsonObject item = new JsonObject();
            item.addProperty("vehicle", id);
            item.addProperty("since", hold.since());
            if (hold.until() != DispatchState.INDEFINITE) {
                item.addProperty("until", hold.until());
            }
            holds.add(item);
            holdsSince.put(id, hold.since());
        });
        root.add("holds", holds);
        final JsonArray stops = new JsonArray();
        state.stops().keySet().forEach(vehicle -> stops.add(Utilities.numberToPaddedHexString(vehicle)));
        root.add("stops", stops);
        final JsonObject limits = new JsonObject();
        state.trainLimits().forEach((vehicle, kph) -> limits.addProperty(Utilities.numberToPaddedHexString(vehicle), kph));
        root.add("trainLimits", limits);
        final JsonArray skips = new JsonArray();
        state.skips().keySet().forEach(vehicle -> skips.add(Utilities.numberToPaddedHexString(vehicle)));
        root.add("skips", skips);
        final JsonObject sections = new JsonObject();
        state.sectionLimits().forEach(sections::addProperty);
        root.add("sectionLimits", sections);
        final JsonObject blocked = new JsonObject();
        state.blockedRails().forEach(blocked::addProperty);
        root.add("blocked", blocked);
        final JsonArray alerts = new JsonArray();
        for (final AlertTracker.Alert alert : DispatchService.alerts(dimension).alerts(TrainSnapshotService.trainNames(), holdsSince, state.blockedRails(), now)) {
            final JsonObject item = new JsonObject();
            item.addProperty("kind", alert.kind());
            item.addProperty("target", alert.target());
            item.addProperty("name", alert.name());
            item.addProperty("duration", alert.durationMs());
            alerts.add(item);
        }
        root.add("alerts", alerts);
        final JsonArray trains = new JsonArray();
        for (final TrainSnapshot.Train train : TrainSnapshotService.get(dimension).trains()) {
            final JsonObject item = new JsonObject();
            item.addProperty("id", train.id());
            item.addProperty("route", train.routeId());
            item.addProperty("name", train.routeName());
            item.addProperty("dest", train.destination());
            item.addProperty("next", train.nextStation());
            item.addProperty("color", train.color());
            item.addProperty("depot", train.depotId());
            item.addProperty("speed", Math.round(train.speedKph()));
            item.addProperty("status", train.status());
            if (!Double.isNaN(train.limitKph())) {
                item.addProperty("limit", Math.round(train.limitKph()));
            }
            if (!train.cars().isEmpty()) {
                item.addProperty("x", Math.round(train.cars().get(0).x()));
                item.addProperty("z", Math.round(train.cars().get(0).z()));
            }
            trains.add(item);
        }
        root.add("trains", trains);
        final JsonArray depots = new JsonArray();
        for (final TrainSnapshotService.DepotStatus depot : TrainSnapshotService.depots(dimension)) {
            final JsonObject item = new JsonObject();
            item.addProperty("id", depot.id());
            item.addProperty("status", depot.status());
            item.addProperty("generatedAt", depot.generatedAt());
            final JsonArray sidings = new JsonArray();
            for (final TrainSnapshotService.SidingStatus siding : depot.sidings()) {
                final JsonObject sidingItem = new JsonObject();
                sidingItem.addProperty("id", siding.id());
                sidingItem.addProperty("vehicles", siding.vehicles());
                sidingItem.addProperty("onRoute", siding.onRoute());
                sidingItem.addProperty("available", siding.available());
                sidings.add(sidingItem);
            }
            item.add("sidings", sidings);
            depots.add(item);
        }
        root.add("depots", depots);
        final JsonObject priorities = new JsonObject();
        state.routePriorities().forEach((route, priority) -> priorities.addProperty(Utilities.numberToPaddedHexString(route), priority));
        root.add("routePriorities", priorities);
        final JsonArray yields = new JsonArray();
        state.yielding().forEach((vehicle, yieldInfo) -> {
            final JsonObject item = new JsonObject();
            item.addProperty("vehicle", Utilities.numberToPaddedHexString(vehicle));
            item.addProperty("for", Utilities.numberToPaddedHexString(yieldInfo.forVehicle()));
            item.addProperty("since", yieldInfo.since());
            yields.add(item);
        });
        root.add("yielding", yields);
        writeJson(response, HttpServletResponse.SC_OK, root.toString());
    }

    static void search(String dimension, HttpServletRequest request, HttpServletResponse response) throws IOException {
        writeJson(response, HttpServletResponse.SC_OK, MapSearch.search(WebSnapshotService.store().get(dimension),
            TrainSnapshotService.get(dimension), request.getParameter("q"), 20));
    }

    static void history(String dimension, HttpServletRequest request, HttpServletResponse response) throws IOException {
        final String bboxText = request.getParameter("bbox");
        BoundingBox box = null;
        if (bboxText != null && !bboxText.isEmpty()) {
            final Optional<BoundingBox> parsed = BoundingBox.parse(bboxText);
            if (parsed.isEmpty()) {
                writeJson(response, HttpServletResponse.SC_BAD_REQUEST, MapJson.error("bad_bbox"));
                return;
            }
            box = parsed.get();
        }
        long since = 0;
        try {
            since = Long.parseLong(request.getParameter("since"));
        } catch (Exception ignored) {
        }
        writeJson(response, HttpServletResponse.SC_OK, TrainSnapshotService.history(dimension).json(box, since, request.getParameter("route")));
    }

    static void players(String dimension, HttpServletResponse response) throws IOException {
        if (!RTEConfig.webMapShowPlayers) {
            final JsonObject root = new JsonObject();
            root.addProperty("enabled", false);
            root.add("players", new JsonArray());
            writeJson(response, HttpServletResponse.SC_OK, root.toString());
            return;
        }
        writeJson(response, HttpServletResponse.SC_OK, WebSnapshotService.players(dimension));
    }

    static void switches(String dimension, HttpServletResponse response) throws IOException {
        writeJson(response, HttpServletResponse.SC_OK, cn.jstxjf_.rte.data.FreeConsistService.cachedSwitches(dimension));
    }

    private static boolean requireDispatcher(WebAuthStore.Session session, HttpServletResponse response) throws IOException {
        if (session == null) {
            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, MapJson.error("login_required"));
            return false;
        }
        if (!WebAuthService.canDispatch(session)) {
            writeJson(response, HttpServletResponse.SC_FORBIDDEN, MapJson.error("not_dispatcher"));
            return false;
        }
        return true;
    }

    private static void setCookie(HttpServletResponse response, String value, long maxAgeSeconds) {
        response.addHeader("Set-Cookie", WebAuthService.COOKIE + "=" + value + "; Path=/rte/; Max-Age=" + maxAgeSeconds + "; HttpOnly; SameSite=Strict");
    }

    private static String readBody(HttpServletRequest request) throws IOException {
        final byte[] data = request.getInputStream().readNBytes(4097);
        return data.length > 4096 ? "" : new String(data, StandardCharsets.UTF_8);
    }

    static void writeJson(HttpServletResponse response, int status, String body) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json; charset=utf-8");
        response.setHeader("Cache-Control", "no-cache");
        response.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
    }
}
