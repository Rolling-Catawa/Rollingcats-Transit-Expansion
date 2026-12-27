package cn.jstxjf_.rte.util;

public final class TrackUnits {

    public static final double RAIL_HEAD_SPACING_CM = 150;

    private static final double STEEPEST_PITCH_DEGREES = 89;

    private TrackUnits() {
    }

    public static double degreesFromPermille(double permille) {
        return Math.toDegrees(Math.atan(permille / 1000));
    }

    public static double permilleFromDegrees(double degrees) {
        return Math.abs(degrees) > STEEPEST_PITCH_DEGREES ? Double.NaN : Math.tan(Math.toRadians(degrees)) * 1000;
    }

    public static String degreesMinutesSeconds(double degrees) {
        final long seconds = Math.round(Math.abs(degrees) * 3600);
        final String sign = degrees < 0 && seconds > 0 ? "-" : "";
        return sign + seconds / 3600 + "\u00B0" + seconds / 60 % 60 + "\u2032" + seconds % 60 + "\u2033";
    }

    public static double cantCentimetres(double rollRadians) {
        return RAIL_HEAD_SPACING_CM * Math.sin(rollRadians);
    }

    public static double rollFromCant(double centimetres) {
        return Math.asin(Math.max(-1, Math.min(1, centimetres / RAIL_HEAD_SPACING_CM)));
    }
}
