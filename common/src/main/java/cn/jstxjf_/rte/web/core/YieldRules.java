package cn.jstxjf_.rte.web.core;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class YieldRules {

    public static final double HORIZON = 1500;
    public static final double DEPARTURE_WINDOW = 600;
    public static final double BEHIND_WINDOW = 1000;
    public static final long MAX_YIELD_MS = 5 * 60_000L;

    private YieldRules() {
    }

    public static Map<Long, Decision> decide(List<TrainPath> trains) {
        final Map<Long, Set<String>> occupied = new HashMap<>();
        for (final TrainPath train : trains) {
            final Set<String> rails = new HashSet<>(train.occupiedRails());
            train.upcoming().forEach((rail, distance) -> {
                if (distance <= 0) {
                    rails.add(rail);
                }
            });
            occupied.put(train.id(), rails);
        }
        final Map<Long, Decision> result = new HashMap<>();
        for (final TrainPath slow : trains) {
            if (!slow.stoppedAtPlatform() || slow.platformRail() == null || slow.departureRails().isEmpty() || departureOccupied(slow, trains, occupied)) {
                continue;
            }
            Decision best = null;
            for (final TrainPath fast : trains) {
                if (fast.id() == slow.id() || fast.priority() <= slow.priority() || fast.speed() <= 0) {
                    continue;
                }
                final Decision candidate = approach(slow, fast);
                if (candidate != null && sharesApproach(slow, fast, candidate.distance()) && !blocked(fast, candidate.distance(), slow.id(), trains, occupied) && (best == null || candidate.distance() < best.distance())) {
                    best = candidate;
                }
            }
            if (best != null) {
                result.put(slow.id(), best);
            }
        }
        return result;
    }

    private static boolean departureOccupied(TrainPath slow, List<TrainPath> trains, Map<Long, Set<String>> occupied) {
        for (final TrainPath other : trains) {
            if (other.id() == slow.id()) {
                continue;
            }
            for (final String rail : occupied.get(other.id())) {
                if (slow.departureRails().contains(rail)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Decision approach(TrainPath slow, TrainPath fast) {
        double distance = Double.MAX_VALUE;
        String rail = null;
        for (final Map.Entry<String, Double> entry : fast.upcoming().entrySet()) {
            if (entry.getKey().equals(slow.platformRail())) {
                return null;
            }
            if (slow.departureRails().contains(entry.getKey())) {
                if (entry.getValue() <= 0) {
                    return null;
                }
                if (entry.getValue() < distance) {
                    distance = entry.getValue();
                    rail = entry.getKey();
                }
            }
        }
        return rail != null && distance <= HORIZON ? new Decision(fast.id(), rail, distance) : null;
    }

    private static boolean sharesApproach(TrainPath slow, TrainPath fast, double mergeDistance) {
        for (final String rail : slow.behindRails()) {
            if (rail.equals(slow.platformRail())) {
                continue;
            }
            final Double distance = fast.upcoming().get(rail);
            if (distance != null && distance < mergeDistance || fast.behindRails().contains(rail)) {
                return true;
            }
        }
        return false;
    }

    private static boolean blocked(TrainPath fast, double mergeDistance, long slowId, List<TrainPath> trains, Map<Long, Set<String>> occupied) {
        final String fastRail = headRail(fast);
        for (final TrainPath other : trains) {
            if (other.id() == fast.id() || other.id() == slowId) {
                continue;
            }
            final String otherHead = headRail(other);
            for (final String rail : occupied.get(other.id())) {
                final Double distance = fast.upcoming().get(rail);
                if (distance == null || distance >= mergeDistance) {
                    continue;
                }
                if (distance > 0 || !rail.equals(otherHead) || other.headOffset() > fast.headOffset()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String headRail(TrainPath train) {
        for (final Map.Entry<String, Double> entry : train.upcoming().entrySet()) {
            if (entry.getValue() <= 0) {
                return entry.getKey();
            }
        }
        return null;
    }

    public record Decision(long forTrain, String rail, double distance) {
    }

    public record TrainPath(long id, int priority, boolean stoppedAtPlatform, String platformRail, List<String> departureRails,
                            Map<String, Double> upcoming, List<String> behindRails, List<String> occupiedRails, double headOffset, double speed) {
    }
}
