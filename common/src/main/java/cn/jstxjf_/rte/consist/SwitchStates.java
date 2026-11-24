package cn.jstxjf_.rte.consist;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SwitchStates {

    public static final double MAX_TURN = Math.toRadians(90);
    public static final double STRAIGHT_TOLERANCE = Math.toRadians(1);

    private final Map<Approach, String> selected = new ConcurrentHashMap<>();

    public static List<Branch> branches(double[] exitHeading, List<Candidate> candidates) {
        final List<Branch> branches = new ArrayList<>();
        for (final Candidate candidate : candidates) {
            final double turn = turn(exitHeading, candidate.entryHeading());
            if (Math.abs(turn) <= MAX_TURN) {
                final Side side = turn > STRAIGHT_TOLERANCE ? Side.LEFT : turn < -STRAIGHT_TOLERANCE ? Side.RIGHT : Side.STRAIGHT;
                branches.add(new Branch(candidate.link(), turn, side));
            }
        }
        branches.sort(Comparator.comparingDouble(Branch::turn).reversed());
        return branches;
    }

    public Branch select(Approach approach, List<Branch> branches) {
        if (branches.isEmpty()) {
            return null;
        }
        final String target = selected.get(approach);
        if (target != null) {
            for (final Branch branch : branches) {
                if (branch.link().segment().equals(target)) {
                    return branch;
                }
            }
        }
        return straightest(branches);
    }

    public boolean set(Approach approach, String segment, List<Branch> branches, boolean occupied) {
        if (occupied) {
            return false;
        }
        for (final Branch branch : branches) {
            if (branch.link().segment().equals(segment)) {
                selected.put(approach, segment);
                return true;
            }
        }
        return false;
    }

    public String cycle(Approach approach, List<Branch> branches, boolean occupied) {
        if (occupied || branches.size() < 2) {
            return null;
        }
        final int current = branches.indexOf(select(approach, branches));
        final String next = branches.get((current + 1) % branches.size()).link().segment();
        selected.put(approach, next);
        return next;
    }

    public String toJson() {
        final JsonObject json = new JsonObject();
        selected.forEach((approach, segment) -> json.addProperty(approach.segment() + (approach.atEnd() ? "|end" : "|start"), segment));
        return json.toString();
    }

    public static SwitchStates fromJson(String text) {
        final SwitchStates states = new SwitchStates();
        try {
            final JsonObject json = JsonParser.parseString(text).getAsJsonObject();
            for (final Map.Entry<String, JsonElement> entry : json.entrySet()) {
                final int bar = entry.getKey().lastIndexOf('|');
                if (bar > 0 && entry.getValue().isJsonPrimitive()) {
                    states.selected.put(new Approach(entry.getKey().substring(0, bar), entry.getKey().endsWith("|end")), entry.getValue().getAsString());
                }
            }
        } catch (RuntimeException e) {
            return new SwitchStates();
        }
        return states;
    }

    private static Branch straightest(List<Branch> branches) {
        Branch best = branches.get(0);
        for (final Branch branch : branches) {
            if (Math.abs(branch.turn()) < Math.abs(best.turn())) {
                best = branch;
            }
        }
        return best;
    }

    private static double turn(double[] from, double[] to) {
        final double dot = from[0] * to[0] + from[1] * to[1];
        final double cross = from[0] * to[1] - from[1] * to[0];
        return -Math.atan2(cross, dot);
    }

    public enum Side {
        LEFT, STRAIGHT, RIGHT
    }

    public record Approach(String segment, boolean atEnd) {
    }

    public record Candidate(TrackGraph.Link link, double[] entryHeading) {
    }

    public record Branch(TrackGraph.Link link, double turn, Side side) {
    }
}
