package cn.jstxjf_.rte.web.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CrossingDetector {

    private static final double HEIGHT_TOLERANCE = 3;
    private static final double END_MARGIN = 3;
    private static final double CELL = 64;

    private CrossingDetector() {
    }

    public static Map<String, Set<String>> find(List<RailLine> rails) {
        final List<Segment> segments = new ArrayList<>();
        for (int r = 0; r < rails.size(); r++) {
            final double[] points = rails.get(r).points();
            for (int i = 0; i + 5 < points.length; i += 3) {
                segments.add(new Segment(r, points[i], points[i + 1], points[i + 2], points[i + 3], points[i + 4], points[i + 5]));
            }
        }
        final Map<Long, List<Segment>> cells = new HashMap<>();
        for (final Segment segment : segments) {
            final long minX = (long) Math.floor(Math.min(segment.x1, segment.x2) / CELL);
            final long maxX = (long) Math.floor(Math.max(segment.x1, segment.x2) / CELL);
            final long minZ = (long) Math.floor(Math.min(segment.z1, segment.z2) / CELL);
            final long maxZ = (long) Math.floor(Math.max(segment.z1, segment.z2) / CELL);
            for (long cx = minX; cx <= maxX; cx++) {
                for (long cz = minZ; cz <= maxZ; cz++) {
                    cells.computeIfAbsent(cx * 1_000_003L + cz, ignored -> new ArrayList<>()).add(segment);
                }
            }
        }
        final Map<String, Set<String>> result = new HashMap<>();
        for (final List<Segment> cell : cells.values()) {
            for (int a = 0; a < cell.size(); a++) {
                for (int b = a + 1; b < cell.size(); b++) {
                    final Segment first = cell.get(a);
                    final Segment second = cell.get(b);
                    if (first.rail == second.rail) {
                        continue;
                    }
                    final String firstId = rails.get(first.rail).id();
                    final String secondId = rails.get(second.rail).id();
                    if (result.getOrDefault(firstId, Set.of()).contains(secondId)) {
                        continue;
                    }
                    final double[] firstPoints = rails.get(first.rail).points();
                    final double[] secondPoints = rails.get(second.rail).points();
                    if (!sharesEnd(firstPoints, secondPoints) && crosses(first, second, firstPoints, secondPoints)) {
                        result.computeIfAbsent(firstId, ignored -> new HashSet<>()).add(secondId);
                        result.computeIfAbsent(secondId, ignored -> new HashSet<>()).add(firstId);
                    }
                }
            }
        }
        return result;
    }

    private static boolean crosses(Segment p, Segment q, double[] pPoints, double[] qPoints) {
        final double rx = p.x2 - p.x1;
        final double rz = p.z2 - p.z1;
        final double sx = q.x2 - q.x1;
        final double sz = q.z2 - q.z1;
        final double denominator = rx * sz - rz * sx;
        if (Math.abs(denominator) < 1e-9) {
            return false;
        }
        final double t = ((q.x1 - p.x1) * sz - (q.z1 - p.z1) * sx) / denominator;
        final double u = ((q.x1 - p.x1) * rz - (q.z1 - p.z1) * rx) / denominator;
        if (t < 0 || t > 1 || u < 0 || u > 1) {
            return false;
        }
        final double x = p.x1 + rx * t;
        final double z = p.z1 + rz * t;
        final double py = p.y1 + (p.y2 - p.y1) * t;
        final double qy = q.y1 + (q.y2 - q.y1) * u;
        return Math.abs(py - qy) <= HEIGHT_TOLERANCE && !nearEnd(pPoints, x, z) && !nearEnd(qPoints, x, z);
    }

    private static boolean sharesEnd(double[] first, double[] second) {
        final int firstLast = first.length - 3;
        final int secondLast = second.length - 3;
        return nearEnd(second, first[0], first[2]) || nearEnd(second, first[firstLast], first[firstLast + 2])
            || nearEnd(first, second[0], second[2]) || nearEnd(first, second[secondLast], second[secondLast + 2]);
    }

    private static boolean nearEnd(double[] points, double x, double z) {
        final int last = points.length - 3;
        return Math.hypot(points[0] - x, points[2] - z) < END_MARGIN || Math.hypot(points[last] - x, points[last + 2] - z) < END_MARGIN;
    }

    public record RailLine(String id, double[] points) {
    }

    private record Segment(int rail, double x1, double y1, double z1, double x2, double y2, double z2) {
    }
}
