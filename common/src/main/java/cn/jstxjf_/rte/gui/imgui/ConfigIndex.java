package cn.jstxjf_.rte.gui.imgui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class ConfigIndex {

    static final String ALL = "all";

    record Row(String page, String group, String file, String key, String title, String help,
               String search, boolean wide, Runnable editor) {
    }

    final Map<String, String> pages = new LinkedHashMap<>();
    private final List<Row> rows = new ArrayList<>();
    private final Map<String, List<Row>> results = new LinkedHashMap<>();
    private String page;
    private String group;
    private String query;

    ConfigIndex(String allLabel) {
        pages.put(ALL, allLabel);
        results.put(ALL, new ArrayList<>());
    }

    void page(String id, String title) {
        page = id;
        group = title;
        pages.put(id, title);
        results.put(id, new ArrayList<>());
    }

    void group(String title) {
        group = title;
    }

    void add(String file, String key, String title, String help, String aliases, boolean wide, Runnable editor) {
        final String search = normalize(String.join(" ", key, title, help, aliases, group, pages.get(page), file));
        rows.add(new Row(page, group, file, key, title, help, search, wide, editor));
        query = null;
    }

    boolean filter(String input) {
        if (input.equals(query)) {
            return false;
        }
        query = input;
        results.values().forEach(List::clear);
        final String[] words = input.strip().split("\\s+");
        for (int i = 0; i < words.length; i++) {
            words[i] = normalize(words[i]);
        }
        for (final Row row : rows) {
            if (matches(row.search(), words)) {
                results.get(row.page()).add(row);
                results.get(ALL).add(row);
            }
        }
        return true;
    }

    List<Row> visible(String id) {
        return results.getOrDefault(id, List.of());
    }

    private static String normalize(String text) {
        final StringBuilder clean = new StringBuilder();
        text.toLowerCase(Locale.ROOT).codePoints().filter(Character::isLetterOrDigit).forEach(clean::appendCodePoint);
        return clean.toString();
    }

    private static boolean matches(String text, String[] words) {
        for (final String word : words) {
            if (!text.contains(word)) {
                return false;
            }
        }
        return true;
    }
}
