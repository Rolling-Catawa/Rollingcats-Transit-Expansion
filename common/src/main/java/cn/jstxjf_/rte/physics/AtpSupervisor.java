package cn.jstxjf_.rte.physics;

import java.util.List;

public final class AtpSupervisor {

    public static final double WARNING_MARGIN = 5 / 3.6;
    public static final double INTERVENTION_MARGIN = 10 / 3.6;
    public static final double BRAKING_SHARE = 0.75;
    public static final double STOPPING_MARGIN = 10;

    private AtpSupervisor() {
    }

    public static Result evaluate(double speed, double lineSpeed, List<Target> targets, double deceleration) {
        double permitted = lineSpeed;
        double targetSpeed = lineSpeed;
        double targetDistance = Double.POSITIVE_INFINITY;
        final double braking = Math.max(0.01, deceleration * BRAKING_SHARE);
        for (final Target target : targets) {
            final double room = Math.max(0, target.distance() - STOPPING_MARGIN);
            final double curve = Math.sqrt(target.speed() * target.speed() + 2 * braking * room);
            if (curve < permitted) {
                permitted = curve;
                targetSpeed = target.speed();
                targetDistance = target.distance();
            }
        }
        final double excess = speed - permitted;
        final Level level = excess <= 0 ? Level.NORMAL : excess <= WARNING_MARGIN ? Level.WARNING : excess <= INTERVENTION_MARGIN ? Level.INTERVENE : Level.EMERGENCY;
        return new Result(level, permitted, targetSpeed, targetDistance);
    }

    public enum Level {
        NORMAL, WARNING, INTERVENE, EMERGENCY
    }

    public record Target(double distance, double speed) {
    }

    public record Result(Level level, double permitted, double targetSpeed, double targetDistance) {
    }
}
