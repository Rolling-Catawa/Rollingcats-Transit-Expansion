package cn.jstxjf_.rte.web.core;

import org.mtr.libraries.com.google.gson.JsonArray;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.mtr.libraries.com.google.gson.JsonParser;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class AuditLog {

    private final int capacity;
    private final ArrayDeque<Entry> entries = new ArrayDeque<>();

    public AuditLog(int capacity) {
        this.capacity = capacity;
    }

    public synchronized void add(Entry entry) {
        entries.addLast(entry);
        while (entries.size() > capacity) {
            entries.removeFirst();
        }
    }

    public synchronized List<Entry> recent(int limit) {
        final List<Entry> result = new ArrayList<>();
        final Iterator<Entry> iterator = entries.descendingIterator();
        while (iterator.hasNext() && result.size() < limit) {
            result.add(iterator.next());
        }
        return result;
    }

    public synchronized void clear() {
        entries.clear();
    }

    public static String toJsonLine(Entry entry) {
        return toJson(entry).toString();
    }

    public static Entry fromJsonLine(String line) {
        final JsonObject item = JsonParser.parseString(line).getAsJsonObject();
        return new Entry(item.get("time").getAsLong(), text(item, "uuid"), text(item, "player"), text(item, "action"), text(item, "dimension"),
            text(item, "target"), text(item, "detail"), item.has("success") && item.get("success").getAsBoolean(), text(item, "result"));
    }

    public static String toJson(List<Entry> entries) {
        final JsonArray array = new JsonArray();
        for (final Entry entry : entries) {
            array.add(toJson(entry));
        }
        final JsonObject root = new JsonObject();
        root.add("entries", array);
        return root.toString();
    }

    private static JsonObject toJson(Entry entry) {
        final JsonObject item = new JsonObject();
        item.addProperty("time", entry.time());
        item.addProperty("uuid", entry.uuid());
        item.addProperty("player", entry.player());
        item.addProperty("action", entry.action());
        item.addProperty("dimension", entry.dimension());
        item.addProperty("target", entry.target());
        item.addProperty("detail", entry.detail());
        item.addProperty("success", entry.success());
        item.addProperty("result", entry.result());
        return item;
    }

    private static String text(JsonObject item, String key) {
        return item.has(key) && !item.get(key).isJsonNull() ? item.get(key).getAsString() : "";
    }

    public record Entry(long time, String uuid, String player, String action, String dimension, String target, String detail,
                        boolean success, String result) {
    }
}
