package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.RTEConfig;
import cn.jstxjf_.rte.web.core.RateLimiter;
import cn.jstxjf_.rte.web.core.WebAuthStore;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;

import java.util.Optional;
import java.util.UUID;

public final class WebAuthService {

    public static final String COOKIE = "rte_session";
    public static final RateLimiter LOGIN_LIMITER = new RateLimiter(10, 60_000);
    public static final RateLimiter DISPATCH_LIMITER = new RateLimiter(60, 60_000);
    private static final String FILE = "sessions.json";
    private static final WebAuthStore STORE = new WebAuthStore();

    private WebAuthService() {
    }

    public static String issueCode(UUID uuid, String name) {
        return STORE.issueCode(uuid.toString(), name, System.currentTimeMillis());
    }

    public static int revokeAll(UUID uuid) {
        final int removed = STORE.revokeAll(uuid.toString());
        save();
        return removed;
    }

    public static Optional<WebAuthStore.Issued> redeem(String code) {
        final Optional<WebAuthStore.Issued> issued = STORE.redeem(code, System.currentTimeMillis());
        issued.ifPresent(ignored -> save());
        return issued;
    }

    public static Optional<WebAuthStore.Session> find(String token) {
        return STORE.find(token, System.currentTimeMillis());
    }

    public static void logout(String token) {
        if (STORE.logout(token)) {
            save();
        }
    }

    public static int permissionLevel(WebAuthStore.Session session) {
        final MinecraftServer server = WebStorage.server();
        if (server == null || session == null) {
            return 0;
        }
        try {
            return server.getProfilePermissions(new GameProfile(UUID.fromString(session.uuid()), session.name()));
        } catch (Exception e) {
            RTE.LOGGER.debug("[WebMap] permission lookup failed", e);
            return 0;
        }
    }

    public static boolean canDispatch(WebAuthStore.Session session) {
        return session != null && permissionLevel(session) >= RTEConfig.webDispatchOpLevel;
    }

    static void load() {
        final String json = WebStorage.read(FILE);
        if (json == null) {
            return;
        }
        try {
            STORE.loadJson(json, System.currentTimeMillis());
        } catch (Exception e) {
            RTE.LOGGER.warn("[WebMap] ignoring unreadable sessions file: {}", e.toString());
        }
    }

    static void save() {
        WebStorage.write(FILE, STORE.toJson(System.currentTimeMillis()));
    }
}
