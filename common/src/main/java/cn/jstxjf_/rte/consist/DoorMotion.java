package cn.jstxjf_.rte.consist;

public final class DoorMotion {

    public static final double FULL_TRAVEL_MILLIS = 3200;
    public static final long MAX_STEP_MILLIS = 250;

    private DoorMotion() {
    }

    public static double step(double value, boolean open, long elapsedMillis) {
        if (elapsedMillis <= 0) {
            return value;
        }
        final double change = Math.min(elapsedMillis, MAX_STEP_MILLIS) / FULL_TRAVEL_MILLIS;
        return Math.max(0, Math.min(1, value + (open ? change : -change)));
    }
}
