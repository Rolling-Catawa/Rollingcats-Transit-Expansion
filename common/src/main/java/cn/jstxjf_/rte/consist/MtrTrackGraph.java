package cn.jstxjf_.rte.consist;

import cn.jstxjf_.rte.physics.TrackGeometry;
import org.mtr.core.data.Data;
import org.mtr.core.data.Position;
import org.mtr.core.data.Rail;
import org.mtr.core.tool.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class MtrTrackGraph implements TrackGraph, LookAhead.Sources {

    private static final double SAMPLE = 1;
    private static final double GRADE_SPAN = 5;
    private static final double CHORD = 30;

    private final Map<String, Segment> segments = new HashMap<>();
    private final Map<Position, List<End>> nodes = new HashMap<>();
    private final Map<SwitchStates.Approach, List<SwitchStates.Branch>> branchCache = new HashMap<>();
    private final Map<String, String> platformNames = new HashMap<>();
    private final SwitchStates switches;
    private final int railCount;
    private final int platformCount;
    private long platformNameFingerprint;

    private MtrTrackGraph(SwitchStates switches, int railCount, int platformCount) {
        this.switches = switches;
        this.railCount = railCount;
        this.platformCount = platformCount;
    }

    public static MtrTrackGraph build(Data data, SwitchStates switches) {
        final MtrTrackGraph graph = new MtrTrackGraph(switches, data.rails.size(), data.platforms.size());
        final Map<Rail, Boolean> seen = new IdentityHashMap<>();
        data.positionsToRail.forEach((from, targets) -> targets.forEach((to, rail) -> {
            if (rail == null || seen.put(rail, true) != null || !rail.isValid()) {
                return;
            }
            final Vector origin = rail.railMath.getPosition(0, false);
            final boolean fromIsStart = distance(origin, from) <= distance(origin, to);
            final Position start = fromIsStart ? from : to;
            final Position end = fromIsStart ? to : from;
            final String id = rail.getHexId();
            graph.segments.put(id, new Segment(rail, start, end, rail.railMath.getLength()));
            graph.nodes.computeIfAbsent(start, ignored -> new ArrayList<>()).add(new End(id, true));
            graph.nodes.computeIfAbsent(end, ignored -> new ArrayList<>()).add(new End(id, false));
        }));
        data.platforms.forEach(platform -> {
            final Position one = platform.getRandomPosition();
            final Position other = one == null ? null : platform.getOtherPosition(one);
            final Map<Position, Rail> targets = one == null ? null : data.positionsToRail.get(one);
            final Rail rail = targets == null || other == null ? null : targets.get(other);
            if (rail == null) {
                return;
            }
            final String station = platform.getStationName();
            final String name = station == null || station.isEmpty() ? platform.getName() : station;
            graph.platformNames.put(rail.getHexId(), name == null ? "" : name.replace('|', ' '));
        });
        graph.platformNameFingerprint = platformNameFingerprint(data);
        return graph;
    }

    public boolean isStale(Data data) {
        return data.rails.size() != railCount || data.platforms.size() != platformCount
            || platformNameFingerprint(data) != platformNameFingerprint;
    }

    private static long platformNameFingerprint(Data data) {
        long fingerprint = 0;
        for (final org.mtr.core.data.Platform platform : data.platforms) {
            final String station = platform.getStationName();
            final String name = platform.getName();
            fingerprint += platform.getId() * 31 + (station == null ? 0 : station.hashCode()) * 17L + (name == null ? 0 : name.hashCode());
        }
        return fingerprint;
    }

    public double speedLimitKph(String segment) {
        final Segment value = segments.get(segment);
        return value == null ? Double.NaN : Math.max(value.rail.getSpeedLimitKilometersPerHour(true), value.rail.getSpeedLimitKilometersPerHour(false));
    }

    @Override
    public double limitKph(String segment) {
        return speedLimitKph(segment);
    }

    @Override
    public String platform(String segment) {
        return platformNames.get(segment);
    }

    public int segmentCount() {
        return segments.size();
    }

    public boolean contains(String segment) {
        return segments.containsKey(segment);
    }

    public Position node(String segment, boolean atEnd) {
        final Segment value = segments.get(segment);
        return value == null ? null : atEnd ? value.end : value.start;
    }

    public List<SwitchStates.Approach> approachesWithChoice(Position node) {
        final List<SwitchStates.Approach> approaches = new ArrayList<>();
        for (final End end : nodes.getOrDefault(node, List.of())) {
            final SwitchStates.Approach approach = new SwitchStates.Approach(end.segment, !end.atStart);
            if (branches(approach).size() > 1) {
                approaches.add(approach);
            }
        }
        return approaches;
    }

    public Position nearestJunction(double x, double y, double z, double maxDistance) {
        Position best = null;
        double bestDistance = maxDistance;
        for (final Position node : nodes.keySet()) {
            final double distance = Math.sqrt(square(node.getX() + 0.5 - x) + square(node.getY() - y) + square(node.getZ() + 0.5 - z));
            if (distance < bestDistance && !approachesWithChoice(node).isEmpty()) {
                bestDistance = distance;
                best = node;
            }
        }
        return best;
    }

    public List<SwitchStates.Branch> branches(SwitchStates.Approach approach) {
        return branchCache.computeIfAbsent(approach, this::computeBranches);
    }

    @Override
    public double length(String segment) {
        final Segment value = segments.get(segment);
        return value == null ? 0 : value.length;
    }

    @Override
    public List<Link> links(String segment, boolean atEnd) {
        final List<SwitchStates.Branch> branches = branches(new SwitchStates.Approach(segment, atEnd));
        final List<Link> links = new ArrayList<>(branches.size());
        for (final SwitchStates.Branch branch : branches) {
            links.add(branch.link());
        }
        return links;
    }

    @Override
    public Link next(String segment, boolean atEnd) {
        final SwitchStates.Approach approach = new SwitchStates.Approach(segment, atEnd);
        final SwitchStates.Branch branch = switches.select(approach, branches(approach));
        return branch == null ? null : branch.link();
    }

    @Override
    public double grade(String segment, double offset, boolean forward) {
        final double length = length(segment);
        if (length <= 0) {
            return 0;
        }
        final Vector behind = position(segment, Math.max(0, offset - GRADE_SPAN));
        final Vector ahead = position(segment, Math.min(length, offset + GRADE_SPAN));
        final double grade = TrackGeometry.grade(behind.x(), behind.y(), behind.z(), ahead.x(), ahead.y(), ahead.z());
        return forward ? grade : -grade;
    }

    @Override
    public double radius(String segment, double offset) {
        final double length = length(segment);
        if (length <= 2 * GRADE_SPAN) {
            return Double.POSITIVE_INFINITY;
        }
        final double middle = Math.max(GRADE_SPAN, Math.min(length - GRADE_SPAN, offset));
        final Vector a = position(segment, middle - GRADE_SPAN);
        final Vector b = position(segment, middle);
        final Vector c = position(segment, middle + GRADE_SPAN);
        return TrackGeometry.radius(a.x(), a.z(), b.x(), b.z(), c.x(), c.z());
    }

    public Vector position(String segment, double offset) {
        final Segment value = segments.get(segment);
        return value == null ? new Vector(0, 0, 0) : value.rail.railMath.getPosition(Math.max(0, Math.min(value.length, offset)), false);
    }

    public TrackLocation nearest(double x, double y, double z, double maxDistance) {
        TrackLocation best = null;
        double bestDistance = maxDistance;
        for (final Map.Entry<String, Segment> entry : segments.entrySet()) {
            final Segment segment = entry.getValue();
            for (double offset = 0; offset <= segment.length; offset += SAMPLE) {
                final Vector point = segment.rail.railMath.getPosition(offset, false);
                final double distance = Math.sqrt(square(point.x() - x) + square(point.y() - y) + square(point.z() - z));
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = new TrackLocation(entry.getKey(), offset, true);
                }
            }
        }
        return best;
    }

    public double[] heading(String segment, double offset, boolean forward) {
        final double length = length(segment);
        final double step = Math.min(SAMPLE, length / 2);
        final double from = forward ? Math.max(0, Math.min(offset, length - step)) : Math.min(length, Math.max(offset, step));
        final Vector a = position(segment, from);
        final Vector b = position(segment, forward ? from + step : from - step);
        return normalise(b.x() - a.x(), b.z() - a.z());
    }

    private List<SwitchStates.Branch> computeBranches(SwitchStates.Approach approach) {
        final Segment segment = segments.get(approach.segment());
        if (segment == null) {
            return List.of();
        }
        final Position node = approach.atEnd() ? segment.end : segment.start;
        final double[] exit = approach.atEnd() ? heading(approach.segment(), segment.length, true) : heading(approach.segment(), 0, false);
        final List<SwitchStates.Candidate> candidates = new ArrayList<>();
        for (final End end : nodes.getOrDefault(node, List.of())) {
            if (end.segment.equals(approach.segment())) {
                continue;
            }
            final double[] entry = chord(end.segment, end.atStart);
            candidates.add(new SwitchStates.Candidate(new Link(end.segment, end.atStart), entry));
        }
        return SwitchStates.branches(exit, candidates);
    }

    public double[] direction(Link link) {
        return chord(link.segment(), link.enterAtStart());
    }

    public java.util.Set<Position> junctionNodes() {
        final java.util.Set<Position> junctions = new java.util.HashSet<>();
        for (final Position node : nodes.keySet()) {
            if (!approachesWithChoice(node).isEmpty()) {
                junctions.add(node);
            }
        }
        return junctions;
    }

    private double[] chord(String segment, boolean fromStart) {
        final double length = length(segment);
        final double reach = Math.min(CHORD, length);
        final Vector node = position(segment, fromStart ? 0 : length);
        final Vector along = position(segment, fromStart ? reach : length - reach);
        return normalise(along.x() - node.x(), along.z() - node.z());
    }

    private static double distance(Vector vector, Position position) {
        return Math.sqrt(square(vector.x() - position.getX() - 0.5) + square(vector.y() - position.getY()) + square(vector.z() - position.getZ() - 0.5));
    }

    private static double square(double value) {
        return value * value;
    }

    private static double[] normalise(double x, double z) {
        final double length = Math.hypot(x, z);
        return length < 1e-9 ? new double[]{1, 0} : new double[]{x / length, z / length};
    }

    private record Segment(Rail rail, Position start, Position end, double length) {
    }

    private record End(String segment, boolean atStart) {
    }
}
