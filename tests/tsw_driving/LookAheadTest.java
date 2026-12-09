import cn.jstxjf_.rte.consist.LookAhead;
import cn.jstxjf_.rte.consist.TrackGraph;
import cn.jstxjf_.rte.consist.TrackLocation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class LookAheadTest {

    private static int failures;

    public static void main(String[] args) {
        findsNextLimitChange();
        platformDistanceIsToMidpoint();
        platformBehindMidpointIsSkipped();
        reverseDirectionWalksBackward();
        deadEndStops();
        loopTerminates();
        respectsMaxDistance();
        if (failures > 0) {
            System.out.println("LookAheadTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("LookAheadTest OK");
    }

    private static final class Line implements TrackGraph, LookAhead.Sources {
        private final Map<String, Double> lengths = new HashMap<>();
        private final Map<String, Double> limits = new HashMap<>();
        private final Map<String, String> platforms = new HashMap<>();
        private final Map<String, Link> forward = new HashMap<>();
        private final Map<String, Link> backward = new HashMap<>();

        Line segment(String id, double length, double limit, String platform) {
            lengths.put(id, length);
            limits.put(id, limit);
            if (platform != null) {
                platforms.put(id, platform);
            }
            return this;
        }

        Line join(String from, String to) {
            forward.put(from, new Link(to, true));
            backward.put(to, new Link(from, false));
            return this;
        }

        @Override
        public double length(String segment) {
            return lengths.getOrDefault(segment, 0.0);
        }

        @Override
        public List<Link> links(String segment, boolean atEnd) {
            final Link link = (atEnd ? forward : backward).get(segment);
            return link == null ? List.of() : List.of(link);
        }

        @Override
        public double limitKph(String segment) {
            return limits.getOrDefault(segment, Double.NaN);
        }

        @Override
        public String platform(String segment) {
            return platforms.get(segment);
        }
    }

    private static Line abc() {
        return new Line().segment("A", 500, 80, null).segment("B", 300, 80, "中山").segment("C", 400, 40, null).join("A", "B").join("B", "C");
    }

    private static void findsNextLimitChange() {
        final LookAhead.Result result = LookAhead.scan(abc(), abc(), new TrackLocation("A", 100, true), 2000);
        check("current limit", 80, result.limitKph());
        check("next limit", 40, result.nextLimitKph());
        check("next limit distance", 700, result.nextLimitDistance());
    }

    private static void platformDistanceIsToMidpoint() {
        final Line line = abc();
        final LookAhead.Result result = LookAhead.scan(line, line, new TrackLocation("A", 100, true), 2000);
        checkTrue("platform name", "中山".equals(result.platform()));
        check("platform distance", 400 + 150, result.platformDistance());
    }

    private static void platformBehindMidpointIsSkipped() {
        final Line line = abc().segment("D", 200, 40, "西门").join("C", "D");
        final LookAhead.Result result = LookAhead.scan(line, line, new TrackLocation("B", 200, true), 2000);
        checkTrue("next platform " + result.platform(), "西门".equals(result.platform()));
        check("next platform distance", 100 + 400 + 100, result.platformDistance());
    }

    private static void reverseDirectionWalksBackward() {
        final Line line = abc();
        final LookAhead.Result result = LookAhead.scan(line, line, new TrackLocation("B", 100, false), 2000);
        check("reverse limit", 80, result.limitKph());
        checkTrue("reverse no change", Double.isNaN(result.nextLimitKph()));
    }

    private static void deadEndStops() {
        final Line line = new Line().segment("A", 500, 80, null);
        final LookAhead.Result result = LookAhead.scan(line, line, new TrackLocation("A", 100, true), 2000);
        checkTrue("dead end no limit", Double.isNaN(result.nextLimitKph()));
        checkTrue("dead end no platform", result.platform() == null);
    }

    private static void loopTerminates() {
        final Line line = new Line().segment("A", 300, 80, null).segment("B", 300, 80, "环站").segment("C", 300, 80, null)
            .join("A", "B").join("B", "C").join("C", "A");
        final long start = System.nanoTime();
        final LookAhead.Result result = LookAhead.scan(line, line, new TrackLocation("A", 0, true), 2000);
        checkTrue("loop platform", "环站".equals(result.platform()));
        check("loop platform distance", 450, result.platformDistance());
        checkTrue("loop fast", System.nanoTime() - start < 100_000_000L);
    }

    private static void respectsMaxDistance() {
        final Line line = new Line().segment("A", 2100, 80, null).segment("C", 100, 40, null).join("A", "C");
        final LookAhead.Result result = LookAhead.scan(line, line, new TrackLocation("A", 0, true), 2000);
        checkTrue("beyond max distance", Double.isNaN(result.nextLimitKph()));
    }

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) > 1e-9) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " got " + actual);
        }
    }

    private static void checkTrue(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
