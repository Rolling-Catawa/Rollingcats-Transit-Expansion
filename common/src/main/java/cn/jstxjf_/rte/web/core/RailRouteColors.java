package cn.jstxjf_.rte.web.core;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RailRouteColors {

    private static final Comparator<RouteUse> PREFERENCE = Comparator.comparingInt((RouteUse use) -> primaryName(use.name()).length())
        .thenComparing(Comparator.comparingInt(RouteUse::platformCount).reversed())
        .thenComparingLong(RouteUse::routeId);

    private RailRouteColors() {
    }

    public static Map<String, Integer> assign(List<RouteUse> uses) {
        final Map<String, RouteUse> chosen = new HashMap<>();
        for (final RouteUse use : uses) {
            for (final String rail : use.railIds()) {
                chosen.merge(rail, use, (current, candidate) -> PREFERENCE.compare(candidate, current) < 0 ? candidate : current);
            }
        }
        final Map<String, Integer> colors = new HashMap<>(chosen.size());
        chosen.forEach((rail, use) -> colors.put(rail, use.color()));
        return colors;
    }

    private static String primaryName(String name) {
        if (name == null) {
            return "";
        }
        final int separator = name.indexOf('|');
        return separator < 0 ? name : name.substring(0, separator);
    }

    public record RouteUse(long routeId, String name, int color, int platformCount, Collection<String> railIds) {
    }
}
