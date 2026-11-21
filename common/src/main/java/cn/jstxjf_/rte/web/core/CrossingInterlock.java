package cn.jstxjf_.rte.web.core;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CrossingInterlock {

    public static final long GRACE_MS = 3000;

    private Map<String, Set<String>> crossings = Map.of();
    private final Map<String, Map<Long, Long>> holds = new HashMap<>();
    private final Map<Long, Set<String>> occupied = new HashMap<>();

    public synchronized void setCrossings(Map<String, Set<String>> crossings) {
        this.crossings = Map.copyOf(crossings);
        holds.keySet().retainAll(this.crossings.keySet());
    }

    public synchronized boolean isCrossing(String rail) {
        return crossings.containsKey(rail);
    }

    public synchronized int crossingCount() {
        return crossings.size();
    }

    public synchronized boolean tryEnter(long vehicle, String rail, List<String> exitRails, long now) {
        final Set<String> conflicts = crossings.get(rail);
        if (conflicts == null) {
            return true;
        }
        for (final String conflict : conflicts) {
            final Map<Long, Long> holders = holds.get(conflict);
            if (holders != null) {
                for (final long holder : holders.keySet()) {
                    if (holder != vehicle) {
                        return false;
                    }
                }
            }
        }
        for (final Map.Entry<Long, Set<String>> entry : occupied.entrySet()) {
            if (entry.getKey() != vehicle) {
                for (final String exit : exitRails) {
                    if (entry.getValue().contains(exit)) {
                        return false;
                    }
                }
            }
        }
        holds.computeIfAbsent(rail, ignored -> new HashMap<>()).put(vehicle, now);
        return true;
    }

    public synchronized void refresh(Map<Long, Presence> presences, long now) {
        occupied.clear();
        presences.forEach((vehicle, presence) -> occupied.put(vehicle, Set.copyOf(presence.occupied())));
        final Iterator<Map.Entry<String, Map<Long, Long>>> rails = holds.entrySet().iterator();
        while (rails.hasNext()) {
            final Map.Entry<String, Map<Long, Long>> entry = rails.next();
            final Iterator<Map.Entry<Long, Long>> holders = entry.getValue().entrySet().iterator();
            while (holders.hasNext()) {
                final Map.Entry<Long, Long> holder = holders.next();
                final Presence presence = presences.get(holder.getKey());
                if (presence == null) {
                    if (now - holder.getValue() > GRACE_MS) {
                        holders.remove();
                    }
                } else if (presence.occupied().contains(entry.getKey()) || presence.moving() && presence.ahead().contains(entry.getKey())) {
                    holder.setValue(now);
                } else {
                    holders.remove();
                }
            }
            if (entry.getValue().isEmpty()) {
                rails.remove();
            }
        }
    }

    public record Presence(Set<String> occupied, Set<String> ahead, boolean moving) {
    }
}
