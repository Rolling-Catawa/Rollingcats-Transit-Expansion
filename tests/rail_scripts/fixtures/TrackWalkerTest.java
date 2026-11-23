import cn.jstxjf_.rte.consist.TrackGraph;
import cn.jstxjf_.rte.consist.TrackLocation;
import cn.jstxjf_.rte.consist.TrackWalker;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TrackWalkerTest {

    public static void main(String[] args) {
        final Graph graph = new Graph();
        graph.segment("a", 100);
        graph.segment("b", 50);
        graph.segment("c", 80);
        graph.segment("d", 60);
        graph.connect("a", true, "b", true);
        graph.connect("b", true, "c", true);
        graph.connect("b", true, "d", true);

        final TrackWalker.Move inside = TrackWalker.advance(graph, new TrackLocation("a", 10, true), 30);
        check(inside.location().equals(new TrackLocation("a", 40, true)) && inside.travelled() == 30 && !inside.blocked(), "moving within a segment just changes the offset");

        final TrackWalker.Move across = TrackWalker.advance(graph, new TrackLocation("a", 90, true), 30);
        check(across.location().equals(new TrackLocation("b", 20, true)), "moving past the end continues onto the connected segment");

        final TrackWalker.Move junction = TrackWalker.advance(graph, new TrackLocation("b", 40, true), 30);
        check(junction.location().equals(new TrackLocation("c", 20, true)), "at a junction the first listed branch is taken");

        final TrackWalker.Move deadEnd = TrackWalker.advance(graph, new TrackLocation("c", 70, true), 30);
        check(deadEnd.blocked() && deadEnd.location().equals(new TrackLocation("c", 80, true)) && deadEnd.travelled() == 10, "a dead end stops the train at the buffer");

        final TrackWalker.Move back = TrackWalker.advance(graph, new TrackLocation("b", 10, true), -30);
        check(back.location().equals(new TrackLocation("a", 80, true)), "a negative distance moves backwards and keeps the facing direction");
        final TrackWalker.Move backToStart = TrackWalker.advance(graph, new TrackLocation("a", 10, true), -30);
        check(backToStart.blocked() && backToStart.location().equals(new TrackLocation("a", 0, true)), "backing into the start of the line stops at the buffer");

        graph.segment("e", 40);
        graph.connect("c", true, "e", false);
        final TrackWalker.Move reversed = TrackWalker.advance(graph, new TrackLocation("c", 70, true), 20);
        check(reversed.location().equals(new TrackLocation("e", 30, false)), "entering a segment from its far end runs along it backwards");

        final List<TrackWalker.Span> spans = TrackWalker.spans(graph, new TrackLocation("b", 20, true), 60);
        check(spans.size() == 2, "a train straddling two segments occupies both");
        check(spans.contains(new TrackWalker.Span("b", 0, 20)) && spans.contains(new TrackWalker.Span("a", 60, 100)), "the occupied stretches are measured behind the front");

        final Map<String, List<TrackWalker.Span>> others = new HashMap<>();
        others.put("c", List.of(new TrackWalker.Span("c", 30, 70)));
        check(near(TrackWalker.gapAhead(graph, new TrackLocation("b", 40, true), 500, others), 40), "the gap ahead runs along the track to the next train");
        check(TrackWalker.gapAhead(graph, new TrackLocation("b", 40, true), 20, others) == Double.POSITIVE_INFINITY, "nothing within the search distance means no gap");
        others.put("e", List.of(new TrackWalker.Span("e", 0, 10)));
        check(near(TrackWalker.gapAhead(graph, new TrackLocation("c", 75, true), 500, others), 35), "a train on a reversed segment is found from the right end");
        final TrackWalker.Junction junction1 = TrackWalker.nextJunction(graph, new TrackLocation("a", 10, true), 500);
        check(junction1 != null && junction1.segment().equals("b") && junction1.atEnd() && near(junction1.distance(), 140), "the next junction with a choice is found along the track");
        check(TrackWalker.nextJunction(graph, new TrackLocation("a", 10, true), 100) == null, "a junction beyond the search distance is not reported");
        check(TrackWalker.nextJunction(graph, new TrackLocation("c", 10, true), 500) == null, "trailing through a junction is not a choice");
        System.out.println("TrackWalkerTest passed");
    }

    private static boolean near(double value, double expected) {
        return Math.abs(value - expected) < 1e-9;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class Graph implements TrackGraph {

        private final Map<String, Double> lengths = new HashMap<>();
        private final Map<String, List<TrackGraph.Link>> starts = new HashMap<>();
        private final Map<String, List<TrackGraph.Link>> ends = new HashMap<>();

        void segment(String id, double length) {
            lengths.put(id, length);
        }

        void connect(String from, boolean fromEnd, String to, boolean toStart) {
            add(fromEnd ? ends : starts, from, new TrackGraph.Link(to, toStart));
            add(toStart ? starts : ends, to, new TrackGraph.Link(from, !fromEnd));
        }

        private static void add(Map<String, List<TrackGraph.Link>> map, String key, TrackGraph.Link link) {
            final List<TrackGraph.Link> list = new java.util.ArrayList<>(map.getOrDefault(key, List.of()));
            list.add(link);
            map.put(key, list);
        }

        @Override
        public double length(String segment) {
            return lengths.getOrDefault(segment, 0.0);
        }

        @Override
        public List<TrackGraph.Link> links(String segment, boolean atEnd) {
            return (atEnd ? ends : starts).getOrDefault(segment, List.of());
        }
    }
}
