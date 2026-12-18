package cn.jstxjf_.rte.util;

public final class RailVerticalProfile {

    public static final int BOTH_ENDS = 0;
    public static final int LOW_END = 1;
    public static final int HIGH_END = 2;

    private RailVerticalProfile() {
    }

    public static int sanitize(int placement) {
        return placement == LOW_END || placement == HIGH_END ? placement : BOTH_ENDS;
    }

    public static double maximumRadius(double rise, double length) {
        return rise <= 0 ? 0 : (rise * rise + length * length) / (2 * rise);
    }

    public static double height(int placement, double startY, double endY, double length, double radius, double distance) {
        final double rise = Math.abs(endY - startY);
        if (rise == 0 || !(length > 0)) {
            return startY;
        }
        final double position = Math.max(0, Math.min(length, distance));
        final boolean flatAtStart = (placement == LOW_END) == (startY < endY);
        final double flatY = flatAtStart ? startY : endY;
        final double openY = flatAtStart ? endY : startY;
        final double offset = riseFromFlatEnd(rise, length, radius, flatAtStart ? position : length - position);
        return flatY + Math.signum(openY - flatY) * Math.max(0, Math.min(rise, offset));
    }

    public static double openEndGradient(double rise, double length, double radius) {
        if (rise <= 0 || !(length > 0)) {
            return 0;
        }
        if (radius < 0) {
            return rise / length;
        }
        final double halfTangent = halfTangent(rise, length, radius);
        return Double.isNaN(halfTangent) ? 2 * rise / length : 2 * halfTangent / (1 - halfTangent * halfTangent);
    }

    private static double riseFromFlatEnd(double rise, double length, double radius, double distance) {
        if (radius < 0) {
            return rise * distance / length;
        }
        final double halfTangent = halfTangent(rise, length, radius);
        if (Double.isNaN(halfTangent)) {
            return rise * (distance / length) * (distance / length);
        }
        final double arcLength = radius * 2 * halfTangent / (1 + halfTangent * halfTangent);
        if (distance < arcLength) {
            return distance * distance / (radius + Math.sqrt(radius * radius - distance * distance));
        }
        return rise - (length - distance) * 2 * halfTangent / (1 - halfTangent * halfTangent);
    }

    private static double halfTangent(double rise, double length, double radius) {
        if (!(radius > 0) || radius > maximumRadius(rise, length)) {
            return Double.NaN;
        }
        final double discriminant = Math.max(0, length * length - rise * (2 * radius - rise));
        final double result = rise / (length + Math.sqrt(discriminant));
        return result < 1 - 1E-6 ? result : Double.NaN;
    }
}
