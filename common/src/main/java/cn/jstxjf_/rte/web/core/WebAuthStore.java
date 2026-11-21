package cn.jstxjf_.rte.web.core;

import org.mtr.libraries.com.google.gson.JsonArray;
import org.mtr.libraries.com.google.gson.JsonElement;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.mtr.libraries.com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

public final class WebAuthStore {

    public static final long CODE_TTL_MS = 5 * 60_000L;
    public static final long SESSION_TTL_MS = 7 * 24 * 3_600_000L;
    public static final int MAX_SESSIONS_PER_PLAYER = 8;
    private static final String CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;

    private final Random random;
    private final Map<String, PendingCode> codes = new HashMap<>();
    private final Map<String, Session> sessions = new HashMap<>();

    public WebAuthStore() {
        this(new SecureRandom());
    }

    public WebAuthStore(Random random) {
        this.random = random;
    }

    public synchronized String issueCode(String uuid, String name, long now) {
        purge(now);
        codes.values().removeIf(code -> code.uuid.equals(uuid));
        String code;
        do {
            final StringBuilder builder = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                builder.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
            }
            code = builder.toString();
        } while (codes.containsKey(code));
        codes.put(code, new PendingCode(uuid, name, now + CODE_TTL_MS));
        return code.substring(0, 4) + "-" + code.substring(4);
    }

    public synchronized Optional<Issued> redeem(String code, long now) {
        purge(now);
        if (code == null) {
            return Optional.empty();
        }
        final String normalized = code.replace("-", "").replace(" ", "").trim().toUpperCase(Locale.ROOT);
        final PendingCode pending = codes.remove(normalized);
        if (pending == null) {
            return Optional.empty();
        }
        final byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        final String token = HexFormat.of().formatHex(bytes);
        final Session session = new Session(hash(token), pending.uuid, pending.name, now, now + SESSION_TTL_MS);
        sessions.put(session.tokenHash(), session);
        trim(pending.uuid);
        return Optional.of(new Issued(token, session));
    }

    public synchronized Optional<Session> find(String token, long now) {
        if (token == null || token.isEmpty()) {
            return Optional.empty();
        }
        final Session session = sessions.get(hash(token));
        if (session == null) {
            return Optional.empty();
        }
        if (session.expiresAt() <= now) {
            sessions.remove(session.tokenHash());
            return Optional.empty();
        }
        return Optional.of(session);
    }

    public synchronized boolean logout(String token) {
        return token != null && sessions.remove(hash(token)) != null;
    }

    public synchronized int revokeAll(String uuid) {
        int removed = 0;
        final Iterator<Session> iterator = sessions.values().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().uuid().equals(uuid)) {
                iterator.remove();
                removed++;
            }
        }
        codes.values().removeIf(code -> code.uuid.equals(uuid));
        return removed;
    }

    public synchronized int sessionCount() {
        return sessions.size();
    }

    public synchronized String toJson(long now) {
        purge(now);
        final JsonArray array = new JsonArray();
        for (final Session session : sessions.values()) {
            final JsonObject item = new JsonObject();
            item.addProperty("hash", session.tokenHash());
            item.addProperty("uuid", session.uuid());
            item.addProperty("name", session.name());
            item.addProperty("created", session.createdAt());
            item.addProperty("expires", session.expiresAt());
            array.add(item);
        }
        final JsonObject root = new JsonObject();
        root.add("sessions", array);
        return root.toString();
    }

    public synchronized void loadJson(String json, long now) {
        sessions.clear();
        final JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (!root.has("sessions")) {
            return;
        }
        for (final JsonElement element : root.getAsJsonArray("sessions")) {
            final JsonObject item = element.getAsJsonObject();
            final Session session = new Session(item.get("hash").getAsString(), item.get("uuid").getAsString(), item.get("name").getAsString(),
                item.get("created").getAsLong(), item.get("expires").getAsLong());
            if (session.expiresAt() > now && session.tokenHash().length() == 64) {
                sessions.put(session.tokenHash(), session);
            }
        }
    }

    private void trim(String uuid) {
        final List<Session> owned = new ArrayList<>();
        for (final Session session : sessions.values()) {
            if (session.uuid().equals(uuid)) {
                owned.add(session);
            }
        }
        owned.sort((a, b) -> Long.compare(a.createdAt(), b.createdAt()));
        for (int i = 0; i < owned.size() - MAX_SESSIONS_PER_PLAYER; i++) {
            sessions.remove(owned.get(i).tokenHash());
        }
    }

    private void purge(long now) {
        codes.values().removeIf(code -> code.expiresAt <= now);
        sessions.values().removeIf(session -> session.expiresAt() <= now);
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public record Session(String tokenHash, String uuid, String name, long createdAt, long expiresAt) {
    }

    public record Issued(String token, Session session) {
    }

    private record PendingCode(String uuid, String name, long expiresAt) {
    }
}
