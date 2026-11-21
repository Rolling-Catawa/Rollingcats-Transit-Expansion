import cn.jstxjf_.rte.web.core.AlertTracker;
import cn.jstxjf_.rte.web.core.AuditLog;
import cn.jstxjf_.rte.web.core.BoundingBox;
import cn.jstxjf_.rte.web.core.MapSearch;
import cn.jstxjf_.rte.web.core.MapSnapshot;
import cn.jstxjf_.rte.web.core.RateLimiter;
import cn.jstxjf_.rte.web.core.TrainHistory;
import cn.jstxjf_.rte.web.core.TrainSnapshot;

import java.util.List;
import java.util.Map;

public class DispatchSupportTest {

    public static void main(String[] args) {
        rateLimiter();
        auditLog();
        alerts();
        history();
        search();
        System.out.println("DispatchSupportTest passed");
    }

    private static void rateLimiter() {
        final RateLimiter limiter = new RateLimiter(3, 3000);
        check(limiter.tryAcquire("a", 0) && limiter.tryAcquire("a", 0) && limiter.tryAcquire("a", 0), "burst allowed");
        check(!limiter.tryAcquire("a", 0), "burst exhausted");
        check(limiter.tryAcquire("b", 0), "keys independent");
        check(limiter.tryAcquire("a", 1000), "refills over time");
        check(!limiter.tryAcquire("a", 1000), "refill is gradual");
    }

    private static void auditLog() {
        final AuditLog log = new AuditLog(2);
        log.add(new AuditLog.Entry(1, "u", "Alice", "hold", "minecraft:overworld", "ab", "", true, "ok"));
        log.add(new AuditLog.Entry(2, "u", "Alice", "skip", "minecraft:overworld", "ab", "", false, "no_platform"));
        log.add(new AuditLog.Entry(3, "u", "Alice", "release", "minecraft:overworld", "ab", "", true, "ok"));
        final List<AuditLog.Entry> recent = log.recent(10);
        check(recent.size() == 2 && recent.get(0).time() == 3 && recent.get(1).time() == 2, "ring buffer newest first");
        final AuditLog.Entry parsed = AuditLog.fromJsonLine(AuditLog.toJsonLine(recent.get(1)));
        check(parsed.equals(recent.get(1)), "json line round trip");
        check(AuditLog.toJson(recent).contains("\"entries\""), "json list");
    }

    private static void alerts() {
        final AlertTracker tracker = new AlertTracker();
        tracker.observe(List.of(new AlertTracker.Observation("a", 0, false, false), new AlertTracker.Observation("b", 0, true, false),
            new AlertTracker.Observation("c", 0, false, true), new AlertTracker.Observation("d", 40, false, false)), 0);
        check(tracker.alerts(Map.of(), Map.of(), Map.of(), 59_999).isEmpty(), "no alert before threshold");
        final List<AlertTracker.Alert> alerts = tracker.alerts(Map.of("a", "Line 1"), Map.of("c", 0L), Map.of("r", 0L), AlertTracker.LONG_BLOCK_THRESHOLD_MS);
        check(alerts.stream().anyMatch(alert -> alert.kind().equals("stalled") && alert.target().equals("a") && alert.name().equals("Line 1")), "stalled train");
        check(alerts.stream().noneMatch(alert -> alert.kind().equals("stalled") && !alert.target().equals("a")), "dwelling and held trains are not stalled");
        check(alerts.stream().anyMatch(alert -> alert.kind().equals("long_hold")), "long hold");
        check(alerts.stream().anyMatch(alert -> alert.kind().equals("long_block")), "long block");
        tracker.observe(List.of(new AlertTracker.Observation("a", 10, false, false)), 70_000);
        check(tracker.alerts(Map.of(), Map.of(), Map.of(), 200_000).isEmpty(), "moving clears stall");
    }

    private static void history() {
        final TrainHistory history = new TrainHistory();
        check(history.record(snapshot(0, 0)), "first frame stored");
        check(!history.record(snapshot(500, 1)), "too soon skipped");
        check(history.record(snapshot(TrainHistory.SAMPLE_INTERVAL_MS, 2)), "second frame");
        history.record(snapshot(TrainHistory.RETENTION_MS + 1, 3));
        check(history.size() == 2, "old frames dropped");
        final String json = history.json(BoundingBox.parse("-100,-100,100,100").orElseThrow(), 0, null);
        check(json.contains("\"frames\":[{\"t\":" + TrainHistory.SAMPLE_INTERVAL_MS), "frames listed oldest first");
        check(json.contains("\"meta\":[{\"trains\""), "meta included once");
        check(history.json(null, 0, "other").contains("\"v\":[]"), "route filter");
    }

    private static TrainSnapshot snapshot(long time, double x) {
        final TrainSnapshot.Car car = new TrainSnapshot.Car("car", x, 64, 0, 0, 20, 3);
        return new TrainSnapshot("minecraft:overworld", time, List.of(new TrainSnapshot.Train("t1", "r1", 0xFF0000, "Line 1|一号线", "East", "Next",
            "TRAIN", 50, false, List.of(car))));
    }

    private static void search() {
        final MapSnapshot snapshot = new MapSnapshot("minecraft:overworld", 1, 0, List.of(),
            List.of(new MapSnapshot.AreaShape("s1", "村庄中站|Medium Village Station", 0x123456, "TRAIN", 0, 0, 10, 20, 60, 70)),
            List.of(new MapSnapshot.AreaShape("d1", "Main Depot", 0, "TRAIN", 100, 100, 110, 110, 60, 70)), List.of(), List.of(),
            List.of(new MapSnapshot.RouteShape("r1", "Line 1|一号线", 0xFF0000, "NORMAL", false, List.of()),
                new MapSnapshot.RouteShape("r2", "Secret Line", 0, "NORMAL", true, List.of())));
        final TrainSnapshot trains = snapshot(0, 5);
        final String station = MapSearch.search(snapshot, trains, "medium", 10);
        check(station.contains("\"kind\":\"station\"") && station.contains("\"x\":5.0") && station.contains("\"z\":10.0"), "station by english prefix");
        check(MapSearch.search(snapshot, trains, "村庄", 10).contains("\"id\":\"s1\""), "station by chinese");
        final String line = MapSearch.search(snapshot, trains, "line 1", 10);
        check(line.indexOf("\"kind\":\"route\"") < line.indexOf("\"kind\":\"train\""), "route ranks above train");
        check(!MapSearch.search(snapshot, trains, "secret", 10).contains("r2"), "hidden route excluded");
        check(MapSearch.search(snapshot, trains, "120, -45", 10).contains("\"kind\":\"coordinate\""), "coordinates");
        check(MapSearch.search(snapshot, trains, "120 64 -45", 10).contains("\"z\":-45.0"), "xyz coordinates use z");
        check(MapSearch.search(snapshot, trains, "", 10).equals("{\"results\":[]}"), "empty query");
        check(MapSearch.search(snapshot, trains, "e", 1).split("\"kind\"").length == 2, "limit respected");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
