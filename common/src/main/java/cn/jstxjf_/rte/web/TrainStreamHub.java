package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.web.core.BoundingBox;
import cn.jstxjf_.rte.web.core.TrainFrames;
import cn.jstxjf_.rte.web.core.TrainSnapshot;
//#if MC>=12101
//$$ import org.mtr.libraries.jakarta.servlet.AsyncContext;
//$$ import org.mtr.libraries.jakarta.servlet.AsyncEvent;
//$$ import org.mtr.libraries.jakarta.servlet.AsyncListener;
//$$ import org.mtr.libraries.jakarta.servlet.ServletOutputStream;
//$$ import org.mtr.libraries.jakarta.servlet.http.HttpServletRequest;
//$$ import org.mtr.libraries.jakarta.servlet.http.HttpServletResponse;
//#else
import org.mtr.libraries.javax.servlet.AsyncContext;
import org.mtr.libraries.javax.servlet.AsyncEvent;
import org.mtr.libraries.javax.servlet.AsyncListener;
import org.mtr.libraries.javax.servlet.ServletOutputStream;
import org.mtr.libraries.javax.servlet.http.HttpServletRequest;
import org.mtr.libraries.javax.servlet.http.HttpServletResponse;
//#endif

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class TrainStreamHub {

    public static final int MAX_SUBSCRIBERS = 64;
    private static final long PUSH_INTERVAL_MS = 500;
    private static final long PING_INTERVAL_MS = 15000;
    private static final CopyOnWriteArrayList<Subscriber> SUBSCRIBERS = new CopyOnWriteArrayList<>();
    private static ScheduledExecutorService executor;

    private TrainStreamHub() {
    }

    public static synchronized boolean subscribe(String dimension, BoundingBox box, HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (SUBSCRIBERS.size() >= MAX_SUBSCRIBERS) {
            return false;
        }
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("text/event-stream; charset=utf-8");
        response.setHeader("Cache-Control", "no-cache");
        final AsyncContext context = request.startAsync();
        context.setTimeout(0);
        final Subscriber subscriber = new Subscriber(dimension, box, context, response.getOutputStream());
        context.addListener(new AsyncListener() {
            @Override
            public void onComplete(AsyncEvent event) {
                SUBSCRIBERS.remove(subscriber);
            }

            @Override
            public void onTimeout(AsyncEvent event) {
                close(subscriber);
            }

            @Override
            public void onError(AsyncEvent event) {
                close(subscriber);
            }

            @Override
            public void onStartAsync(AsyncEvent event) {
            }
        });
        SUBSCRIBERS.add(subscriber);
        if (executor == null) {
            WebSnapshotService.setStreamShutdown(TrainStreamHub::shutdown);
            executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
                final Thread thread = new Thread(runnable, "RTE-WebMap-Stream");
                thread.setDaemon(true);
                return thread;
            });
            executor.scheduleWithFixedDelay(TrainStreamHub::pushAll, 0, PUSH_INTERVAL_MS, TimeUnit.MILLISECONDS);
        }
        return true;
    }

    public static int subscriberCount() {
        return SUBSCRIBERS.size();
    }

    public static synchronized void shutdown() {
        for (final Subscriber subscriber : SUBSCRIBERS) {
            close(subscriber);
        }
        SUBSCRIBERS.clear();
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    private static void pushAll() {
        final long now = System.currentTimeMillis();
        if (!SUBSCRIBERS.isEmpty()) {
            WebSnapshotService.touch();
        }
        for (final Subscriber subscriber : SUBSCRIBERS) {
            try {
                push(subscriber, now);
            } catch (Exception e) {
                close(subscriber);
            }
        }
    }

    private static void push(Subscriber subscriber, long now) throws IOException {
        final TrainSnapshot snapshot = TrainSnapshotService.get(subscriber.dimension);
        final StringBuilder output = new StringBuilder();
        if (snapshot.builtAtMillis() > subscriber.lastSnapshotTime) {
            subscriber.lastSnapshotTime = snapshot.builtAtMillis();
            final List<TrainSnapshot.Train> trains = TrainFrames.select(snapshot, subscriber.box, TrainFrames.MAX_TRAINS);
            final String meta = TrainFrames.meta(trains, subscriber.sentKeys, subscriber::index);
            if (!meta.isEmpty()) {
                output.append("event: meta\ndata: ").append(meta).append("\n\n");
            }
            output.append("event: positions\ndata: ").append(TrainFrames.positions(trains, snapshot.builtAtMillis(), subscriber::index)).append("\n\n");
        }
        if (output.isEmpty() && now - subscriber.lastWriteTime >= PING_INTERVAL_MS) {
            output.append(": ping\n\n");
        }
        if (!output.isEmpty()) {
            subscriber.output.write(output.toString().getBytes(StandardCharsets.UTF_8));
            subscriber.output.flush();
            subscriber.lastWriteTime = now;
        }
    }

    private static void close(Subscriber subscriber) {
        SUBSCRIBERS.remove(subscriber);
        try {
            subscriber.context.complete();
        } catch (Exception e) {
            RTE.LOGGER.debug("[WebMap] stream close failed", e);
        }
    }

    private static final class Subscriber {

        private final String dimension;
        private final BoundingBox box;
        private final AsyncContext context;
        private final ServletOutputStream output;
        private final Map<String, String> sentKeys = new HashMap<>();
        private final Map<String, Integer> indices = new HashMap<>();
        private long lastSnapshotTime;
        private long lastWriteTime;

        private Subscriber(String dimension, BoundingBox box, AsyncContext context, ServletOutputStream output) {
            this.dimension = dimension;
            this.box = box;
            this.context = context;
            this.output = output;
        }

        private int index(String id) {
            return indices.computeIfAbsent(id, ignored -> indices.size());
        }
    }
}
