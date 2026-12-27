package cn.jstxjf_.rte.consist;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class TrackWalker {

    private static final int MAX_SEGMENTS = 10000;
    private static final double EPSILON = 1e-9;

    private TrackWalker() {
    }

    public static Move advance(TrackGraph graph, TrackLocation start, double distance) {
        final boolean facingMotion = distance >= 0;
        String segment = start.segment();
        double offset = start.offset();
        boolean towardEnd = start.forward() == facingMotion;
        double remaining = Math.abs(distance);
        double travelled = 0;
        for (int guard = 0; guard < MAX_SEGMENTS; guard++) {
            final double length = graph.length(segment);
            final double room = towardEnd ? length - offset : offset;
            if (remaining <= room + EPSILON) {
                offset = towardEnd ? offset + remaining : offset - remaining;
                travelled += remaining;
                return new Move(location(segment, clamp(offset, length), towardEnd, facingMotion), travelled, false);
            }
            remaining -= room;
            travelled += room;
            final TrackGraph.Link link = graph.next(segment, towardEnd);
            if (link == null) {
                return new Move(location(segment, towardEnd ? length : 0, towardEnd, facingMotion), travelled, true);
            }
            segment = link.segment();
            towardEnd = link.enterAtStart();
            offset = towardEnd ? 0 : graph.length(segment);
        }
        return new Move(location(segment, offset, towardEnd, facingMotion), travelled, true);
    }

    public static List<Span> spans(TrackGraph graph, TrackLocation front, double length) {
        final List<Span> spans = new ArrayList<>();
        String segment = front.segment();
        double offset = front.offset();
        boolean towardEnd = !front.forward();
        double remaining = length;
        for (int guard = 0; guard < MAX_SEGMENTS && remaining > EPSILON; guard++) {
            final double segmentLength = graph.length(segment);
            final double room = towardEnd ? segmentLength - offset : offset;
            final double used = Math.min(room, remaining);
            final double other = towardEnd ? offset + used : offset - used;
            spans.add(new Span(segment, Math.min(offset, other), Math.max(offset, other)));
            remaining -= used;
            if (remaining <= EPSILON) {
                break;
            }
            final TrackGraph.Link link = graph.next(segment, towardEnd);
            if (link == null) {
                break;
            }
            segment = link.segment();
            towardEnd = link.enterAtStart();
            offset = towardEnd ? 0 : graph.length(segment);
        }
        return spans;
    }

    public static double gapAhead(TrackGraph graph, TrackLocation front, double maxDistance, Map<String, List<Span>> others) {
        String segment = front.segment();
        double offset = front.offset();
        boolean towardEnd = front.forward();
        double travelled = 0;
        for (int guard = 0; guard < MAX_SEGMENTS && travelled <= maxDistance; guard++) {
            final double length = graph.length(segment);
            double nearest = Double.POSITIVE_INFINITY;
            for (final Span span : others.getOrDefault(segment, List.of())) {
                // Touching an occupied span behind us is not an obstruction when moving away.
                if (span.to() - span.from() <= EPSILON
                    || (towardEnd && span.to() <= offset + EPSILON)
                    || (!towardEnd && span.from() >= offset - EPSILON)) {
                    continue;
                }
                if (span.from() - EPSILON <= offset && offset <= span.to() + EPSILON) {
                    nearest = 0;
                } else if (towardEnd && span.from() >= offset) {
                    nearest = Math.min(nearest, span.from() - offset);
                } else if (!towardEnd && span.to() <= offset) {
                    nearest = Math.min(nearest, offset - span.to());
                }
            }
            if (nearest < Double.POSITIVE_INFINITY) {
                final double gap = travelled + nearest;
                return gap <= maxDistance ? gap : Double.POSITIVE_INFINITY;
            }
            travelled += towardEnd ? length - offset : offset;
            final TrackGraph.Link link = graph.next(segment, towardEnd);
            if (link == null) {
                break;
            }
            segment = link.segment();
            towardEnd = link.enterAtStart();
            offset = towardEnd ? 0 : graph.length(segment);
        }
        return Double.POSITIVE_INFINITY;
    }

    public static Junction nextJunction(TrackGraph graph, TrackLocation from, double maxDistance) {
        String segment = from.segment();
        double offset = from.offset();
        boolean towardEnd = from.forward();
        double travelled = 0;
        for (int guard = 0; guard < MAX_SEGMENTS; guard++) {
            travelled += towardEnd ? graph.length(segment) - offset : offset;
            if (travelled > maxDistance) {
                return null;
            }
            if (graph.links(segment, towardEnd).size() > 1) {
                return new Junction(segment, towardEnd, travelled);
            }
            final TrackGraph.Link link = graph.next(segment, towardEnd);
            if (link == null) {
                return null;
            }
            segment = link.segment();
            towardEnd = link.enterAtStart();
            offset = towardEnd ? 0 : graph.length(segment);
        }
        return null;
    }

    private static TrackLocation location(String segment, double offset, boolean towardEnd, boolean facingMotion) {
        return new TrackLocation(segment, offset, facingMotion == towardEnd);
    }

    private static double clamp(double offset, double length) {
        return Math.max(0, Math.min(length, offset));
    }

    public record Move(TrackLocation location, double travelled, boolean blocked) {
    }

    public record Span(String segment, double from, double to) {
    }

    public record Junction(String segment, boolean atEnd, double distance) {
    }
}
