package cn.jstxjf_.rte.web.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class TrainHistory {

    public static final long RETENTION_MS = 10 * 60_000L;
    public static final long SAMPLE_INTERVAL_MS = 2000;
    public static final int MAX_TRAINS_PER_FRAME = 300;

    private final ArrayDeque<TrainSnapshot> frames = new ArrayDeque<>();

    public synchronized boolean record(TrainSnapshot snapshot) {
        final TrainSnapshot last = frames.peekLast();
        if (last != null && snapshot.builtAtMillis() - last.builtAtMillis() < SAMPLE_INTERVAL_MS) {
            return false;
        }
        frames.addLast(snapshot);
        while (!frames.isEmpty() && snapshot.builtAtMillis() - frames.peekFirst().builtAtMillis() > RETENTION_MS) {
            frames.removeFirst();
        }
        return true;
    }

    public synchronized int size() {
        return frames.size();
    }

    public synchronized void clear() {
        frames.clear();
    }

    public synchronized String json(BoundingBox box, long since, String routeFilter) {
        final Map<String, Integer> indices = new HashMap<>();
        final Map<String, String> sent = new HashMap<>();
        final StringBuilder builder = new StringBuilder(4096);
        builder.append("{\"retention\":").append(RETENTION_MS).append(",\"frames\":[");
        final List<String> metas = new ArrayList<>();
        boolean first = true;
        final Iterator<TrainSnapshot> iterator = frames.iterator();
        while (iterator.hasNext()) {
            final TrainSnapshot snapshot = iterator.next();
            if (snapshot.builtAtMillis() < since) {
                continue;
            }
            List<TrainSnapshot.Train> trains = box == null ? snapshot.trains() : TrainFrames.select(snapshot, box, MAX_TRAINS_PER_FRAME);
            if (routeFilter != null && !routeFilter.isEmpty()) {
                final List<TrainSnapshot.Train> filtered = new ArrayList<>();
                for (final TrainSnapshot.Train train : trains) {
                    if (routeFilter.equals(train.routeId())) {
                        filtered.add(train);
                    }
                }
                trains = filtered;
            }
            if (trains.size() > MAX_TRAINS_PER_FRAME) {
                trains = trains.subList(0, MAX_TRAINS_PER_FRAME);
            }
            final String meta = TrainFrames.meta(trains, sent, id -> indices.computeIfAbsent(id, ignored -> indices.size()));
            if (!meta.isEmpty()) {
                metas.add(meta);
            }
            if (!first) {
                builder.append(',');
            }
            first = false;
            builder.append(TrainFrames.positions(trains, snapshot.builtAtMillis(), id -> indices.computeIfAbsent(id, ignored -> indices.size())));
        }
        builder.append("],\"meta\":[");
        for (int i = 0; i < metas.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(metas.get(i));
        }
        return builder.append("]}").toString();
    }
}
