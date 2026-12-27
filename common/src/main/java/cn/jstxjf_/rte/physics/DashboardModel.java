package cn.jstxjf_.rte.physics;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class DashboardModel {

    public static final int MAX_POWER = 5;
    public static final int MAX_BRAKE = 7;
    public static final int EMERGENCY = -MAX_BRAKE - 1;
    private static final double SCALE_HEADROOM = 1.2;
    private static final double SCALE_STEP = 20;
    private static final double DEFAULT_SCALE = 40;

    private DashboardModel() {
    }

    public static List<String> notchLadder() {
        final List<String> ladder = new ArrayList<>();
        for (int power = MAX_POWER; power >= 1; power--) {
            ladder.add("P" + power);
        }
        ladder.add("N");
        for (int brake = 1; brake <= MAX_BRAKE; brake++) {
            ladder.add("B" + brake);
        }
        ladder.add("EB");
        return ladder;
    }

    public static int ladderIndex(int notch) {
        final int clamped = Math.max(EMERGENCY, Math.min(MAX_POWER, notch));
        return MAX_POWER - clamped;
    }

    public static int notchFromMtr(int level, int fullNotch) {
        final int full = Math.max(1, fullNotch);
        if (level > 0) {
            return Math.min(MAX_POWER, (int) Math.ceil(level * (double) MAX_POWER / full));
        }
        if (level < 0) {
            return level < -full ? EMERGENCY : -Math.min(MAX_BRAKE, (int) Math.ceil(-level * (double) MAX_BRAKE / full));
        }
        return 0;
    }

    public static double scaleMax(double topSpeedKph) {
        if (!(topSpeedKph > 0) || !Double.isFinite(topSpeedKph)) {
            return DEFAULT_SCALE;
        }
        return Math.ceil(topSpeedKph * SCALE_HEADROOM / SCALE_STEP) * SCALE_STEP;
    }

    public static double fraction(double speedKph, double scaleKph) {
        if (!(scaleKph > 0) || !Double.isFinite(speedKph)) {
            return 0;
        }
        return Math.max(0, Math.min(1, speedKph / scaleKph));
    }

    public static String distance(double metres) {
        if (!Double.isFinite(metres)) {
            return "--";
        }
        if (metres < 1000) {
            return Math.round(Math.max(0, metres)) + " m";
        }
        return String.format(Locale.ROOT, "%.1f km", metres / 1000);
    }
}
