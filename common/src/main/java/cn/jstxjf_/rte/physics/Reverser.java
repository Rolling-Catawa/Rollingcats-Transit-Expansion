package cn.jstxjf_.rte.physics;

import java.util.Locale;

public enum Reverser {
    FORWARD(1), NEUTRAL(0), REVERSE(-1);

    public static final double STANDSTILL = 0.1;
    public static final double MAX_REVERSE_SPEED = 10 / 3.6;
    public static final double MAX_REVERSE_DISTANCE = 50;

    private final int direction;

    Reverser(int direction) {
        this.direction = direction;
    }

    public int tractionDirection() {
        return direction;
    }

    public Reverser next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static boolean canChange(double speed) {
        return Math.abs(speed) < STANDSTILL;
    }

    public static Reverser fromName(String name) {
        if (name != null) {
            for (final Reverser reverser : values()) {
                if (reverser.name().equals(name.toUpperCase(Locale.ROOT))) {
                    return reverser;
                }
            }
        }
        return FORWARD;
    }

    public static double reverseLimit(double progress, double pathStart, double reverseStartProgress, double trainLength) {
        final double byDistance = MAX_REVERSE_DISTANCE - Math.max(0, reverseStartProgress - progress);
        final double byPath = progress - trainLength - pathStart;
        return Math.max(0, Math.min(byDistance, byPath));
    }

    public static double cappedReverseSpeed(double speed) {
        return Math.min(speed, MAX_REVERSE_SPEED);
    }
}
