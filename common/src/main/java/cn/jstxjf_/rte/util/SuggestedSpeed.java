package cn.jstxjf_.rte.util;

public final class SuggestedSpeed {

    public static final double MIN_KPH = 5;
    public static final double MAX_KPH = 350;

    private static final double GRAVITY = 9.81;
    private static final double RAIL_HEAD_SPACING_MM = 1500;
    private static final double GENERAL_TOTAL_CANT_MM = 140;
    private static final double GENERAL_CANT_DEFICIENCY_MM = 70;
    private static final double SMALLEST_COSINE = 0.1;

    private SuggestedSpeed() {
    }

    public static double withoutCant(double radius) {
        return fromAcceleration(radius, GRAVITY * GENERAL_TOTAL_CANT_MM / RAIL_HEAD_SPACING_MM);
    }

    public static double withCant(double radius, double inwardRoll) {
        final double cosine = Math.cos(inwardRoll);
        if (cosine < SMALLEST_COSINE) {
            return inwardRoll > 0 ? MAX_KPH : MIN_KPH;
        }
        return fromAcceleration(radius, GRAVITY * (Math.sin(inwardRoll) + GENERAL_CANT_DEFICIENCY_MM / RAIL_HEAD_SPACING_MM) / cosine);
    }

    public static double inwardRoll(double roll, double beforeX, double beforeZ, double afterX, double afterZ) {
        return beforeX * afterZ - beforeZ * afterX >= 0 ? roll : -roll;
    }

    private static double fromAcceleration(double radius, double acceleration) {
        final double speed = Math.sqrt(Math.max(0, acceleration * radius)) * 3.6;
        return Math.max(MIN_KPH, Math.min(MAX_KPH, speed));
    }
}
