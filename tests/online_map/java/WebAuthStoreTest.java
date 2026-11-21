import cn.jstxjf_.rte.web.core.WebAuthStore;

import java.util.Optional;
import java.util.Random;

public class WebAuthStoreTest {

    public static void main(String[] args) {
        final WebAuthStore store = new WebAuthStore(new Random(1));
        final String code = store.issueCode("u1", "Alice", 1000);
        check(code.matches("[A-Z2-9]{4}-[A-Z2-9]{4}"), "code format " + code);
        check(store.redeem("WRONG-CODE", 1000).isEmpty(), "unknown code rejected");
        final Optional<WebAuthStore.Issued> issued = store.redeem(code.toLowerCase().replace("-", " "), 2000);
        check(issued.isPresent(), "code redeemed case-insensitively");
        check(store.redeem(code, 2000).isEmpty(), "code single use");
        final String token = issued.get().token();
        check(token.length() == 64, "token length");
        check(store.find(token, 3000).map(WebAuthStore.Session::name).orElse("").equals("Alice"), "session found");
        check(store.find(token + "x", 3000).isEmpty(), "wrong token rejected");
        check(store.find(token, 2000 + WebAuthStore.SESSION_TTL_MS).isEmpty(), "session expires");

        final String expired = store.issueCode("u2", "Bob", 0);
        check(store.redeem(expired, WebAuthStore.CODE_TTL_MS).isEmpty(), "code expires");

        final String first = store.issueCode("u3", "Carol", 0);
        final String second = store.issueCode("u3", "Carol", 10);
        check(store.redeem(first, 20).isEmpty() || first.equals(second), "new code replaces old one");
        final String carolToken = store.redeem(second, 20).orElseThrow().token();

        final String json = store.toJson(30);
        check(!json.contains(carolToken), "raw token never persisted");
        final WebAuthStore restored = new WebAuthStore(new Random(2));
        restored.loadJson(json, 40);
        check(restored.find(carolToken, 50).isPresent(), "session survives reload");
        check(restored.revokeAll("u3") == 1, "revoke all");
        check(restored.find(carolToken, 50).isEmpty(), "revoked session gone");

        final WebAuthStore many = new WebAuthStore(new Random(3));
        String oldest = null;
        for (int i = 0; i < WebAuthStore.MAX_SESSIONS_PER_PLAYER + 2; i++) {
            final String token2 = many.redeem(many.issueCode("u4", "Dan", i), i).orElseThrow().token();
            if (i == 0) {
                oldest = token2;
            }
        }
        check(many.sessionCount() == WebAuthStore.MAX_SESSIONS_PER_PLAYER, "sessions per player capped");
        check(many.find(oldest, 100).isEmpty(), "oldest session dropped");
        check(many.logout(many.redeem(many.issueCode("u5", "Eve", 0), 0).orElseThrow().token()), "logout removes");
        System.out.println("WebAuthStoreTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
