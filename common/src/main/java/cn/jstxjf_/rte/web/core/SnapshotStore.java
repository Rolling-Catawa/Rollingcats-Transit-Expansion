package cn.jstxjf_.rte.web.core;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public final class SnapshotStore {

    private final ConcurrentHashMap<String, MapSnapshot> snapshots = new ConcurrentHashMap<>();

    public void publish(MapSnapshot snapshot) {
        snapshots.compute(snapshot.dimension(), (dimension, current) -> current == null || snapshot.version() > current.version() ? snapshot : current);
    }

    public MapSnapshot get(String dimension) {
        final MapSnapshot snapshot = snapshots.get(dimension);
        return snapshot == null ? MapSnapshot.empty(dimension) : snapshot;
    }

    public void clear() {
        snapshots.clear();
    }

    public List<String> dimensions() {
        final List<String> dimensions = new ArrayList<>(snapshots.keySet());
        dimensions.sort(null);
        return dimensions;
    }
}
