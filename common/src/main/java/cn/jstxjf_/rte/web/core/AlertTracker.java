package cn.jstxjf_.rte.web.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AlertTracker {

    public static final long STALL_THRESHOLD_MS = 60_000;
    public static final long LONG_HOLD_THRESHOLD_MS = 5 * 60_000;
    public static final long LONG_BLOCK_THRESHOLD_MS = 30 * 60_000;

    private final Map<String, Long> stoppedSince = new HashMap<>();

    public synchronized void observe(List<Observation> observations, long now) {
        final Set<String> seen = new HashSet<>();
        for (final Observation observation : observations) {
            seen.add(observation.id());
            if (observation.speedKph() <= 0 && !observation.dwelling() && !observation.dispatcherHeld()) {
                stoppedSince.putIfAbsent(observation.id(), now);
            } else {
                stoppedSince.remove(observation.id());
            }
        }
        stoppedSince.keySet().retainAll(seen);
    }

    public synchronized List<Alert> alerts(Map<String, String> names, Map<String, Long> holdsSince, Map<String, Long> blockedSince, long now) {
        final List<Alert> alerts = new ArrayList<>();
        stoppedSince.forEach((id, since) -> {
            if (now - since >= STALL_THRESHOLD_MS) {
                alerts.add(new Alert("stalled", id, names.getOrDefault(id, ""), now - since));
            }
        });
        holdsSince.forEach((id, since) -> {
            if (now - since >= LONG_HOLD_THRESHOLD_MS) {
                alerts.add(new Alert("long_hold", id, names.getOrDefault(id, ""), now - since));
            }
        });
        blockedSince.forEach((rail, since) -> {
            if (now - since >= LONG_BLOCK_THRESHOLD_MS) {
                alerts.add(new Alert("long_block", rail, "", now - since));
            }
        });
        alerts.sort((a, b) -> Long.compare(b.durationMs(), a.durationMs()));
        return alerts;
    }

    public synchronized void clear() {
        stoppedSince.clear();
    }

    public record Observation(String id, double speedKph, boolean dwelling, boolean dispatcherHeld) {
    }

    public record Alert(String kind, String target, String name, long durationMs) {
    }
}
