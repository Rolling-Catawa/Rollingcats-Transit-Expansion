package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.data.BezierCurve.Vec3;
import cn.jstxjf_.rte.track.RailTrackPath;
import cn.jstxjf_.rte.util.SuggestedSpeed;
import org.mtr.core.data.Rail;

import java.util.ArrayList;
import java.util.List;

public final class RailGeometryAnalysis {

    public static final int RATING_GREEN = 0;
    public static final int RATING_YELLOW = 1;
    public static final int RATING_RED = 2;

    private static final double STRAIGHT_RADIUS_THRESHOLD = 5000;
    private static final double SMALLEST_CANT_RADIANS = 1E-4;

    public record Analysis(double lengthMeters, Double minRadiusMeters, double maxGradePermille, double suggestedSpeedKph, int rating) {
    }

    public static Analysis analyze(Rail rail) {
        try {
            final RailTrackPath path = new RailTrackPath(rail);
            final double length = path.length();
            if (!Double.isFinite(length) || length < 1) {
                return null;
            }

            final double step = cn.jstxjf_.rte.util.RailSampling.boundedInterval(Math.max(0.5, Math.min(3, length / 256)), length);
            final List<Vec3> points = new ArrayList<>();
            for (double distance = 0; distance <= length + 1e-9; distance += step) {
                points.add(path.sampleByDistance(Math.min(distance, length)).position());
            }
            if (points.size() < 3) {
                return null;
            }

            final RailExtraSupplier cantedRail = cantedRail(rail);
            double suggestedSpeed = SuggestedSpeed.MAX_KPH;
            Double minRadius = null;
            for (int i = 1; i < points.size() - 1; i++) {
                final Double radius = circumradiusXZ(points.get(i - 1), points.get(i), points.get(i + 1));
                if (radius == null || radius >= STRAIGHT_RADIUS_THRESHOLD) {
                    continue;
                }
                if (minRadius == null || radius < minRadius) {
                    minRadius = radius;
                }
                final double speed = cantedRail == null
                    ? SuggestedSpeed.withoutCant(radius)
                    : SuggestedSpeed.withCant(radius, inwardRoll(cantedRail, i * step / length, points.get(i - 1), points.get(i), points.get(i + 1)));
                suggestedSpeed = Math.min(suggestedSpeed, speed);
            }

            double maxGrade = 0;
            for (int i = 1; i < points.size(); i++) {
                final Vec3 a = points.get(i - 1);
                final Vec3 b = points.get(i);
                final double dx = b.x - a.x;
                final double dz = b.z - a.z;
                final double horizontal = Math.sqrt(dx * dx + dz * dz);
                if (horizontal > 0.05) {
                    maxGrade = Math.max(maxGrade, Math.abs(b.y - a.y) / horizontal * 1000);
                }
            }

            final int radiusRating = minRadius == null ? RATING_GREEN
                : minRadius >= 120 ? RATING_GREEN
                : minRadius >= 35 ? RATING_YELLOW
                : RATING_RED;
            final int gradeRating = maxGrade <= 45 ? RATING_GREEN
                : maxGrade <= 90 ? RATING_YELLOW
                : RATING_RED;

            return new Analysis(length, minRadius, maxGrade, suggestedSpeed, Math.max(radiusRating, gradeRating));
        } catch (Exception e) {
            return null;
        }
    }

    private static RailExtraSupplier cantedRail(Rail rail) {
        if (!((Object) rail instanceof RailExtraSupplier extra) || extra.getRollAngleMap() == null) {
            return null;
        }
        for (final Float angle : extra.getRollAngleMap().values()) {
            if (angle != null && Math.abs(angle) > SMALLEST_CANT_RADIANS) {
                return extra;
            }
        }
        return null;
    }

    private static double inwardRoll(RailExtraSupplier rail, double fraction, Vec3 before, Vec3 middle, Vec3 after) {
        final boolean fromFirstNode = rail.railMathStartsAtPosition1();
        final double roll = RailExtraSupplier.getRollAngle(rail, rail.getLength() * (fromFirstNode ? fraction : 1 - fraction));
        return SuggestedSpeed.inwardRoll(fromFirstNode ? roll : -roll,
            middle.x - before.x, middle.z - before.z, after.x - middle.x, after.z - middle.z);
    }

    static Double circumradiusXZ(Vec3 p1, Vec3 p2, Vec3 p3) {
        final double ax = p1.x, az = p1.z;
        final double bx = p2.x, bz = p2.z;
        final double cx = p3.x, cz = p3.z;
        final double a = Math.hypot(bx - cx, bz - cz);
        final double b = Math.hypot(ax - cx, az - cz);
        final double c = Math.hypot(ax - bx, az - bz);
        final double cross = (bx - ax) * (cz - az) - (bz - az) * (cx - ax);
        final double area = Math.abs(cross) / 2;
        if (area < 1e-6) {
            return null;
        }
        return a * b * c / (4 * area);
    }

    private RailGeometryAnalysis() {
    }
}
