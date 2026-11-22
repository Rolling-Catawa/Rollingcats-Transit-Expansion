package cn.jstxjf_.rte.web.core;

public final class DwellHold {

    public static final long DOOR_DELAY = 1000;
    public static final long DOOR_MOVE_TIME = 3200;

    private DwellHold() {
    }

    public static long doorCloseTime(long totalDwell) {
        return Math.max(totalDwell / 2, totalDwell - DOOR_MOVE_TIME - DOOR_DELAY);
    }

    public static boolean forceDoors(long totalDwell, long millisElapsed) {
        return latestOpenElapsed(totalDwell, millisElapsed) < DOOR_DELAY;
    }

    public static long heldElapsed(long totalDwell, long elapsed, long millisElapsed) {
        if (forceDoors(totalDwell, millisElapsed)) {
            return elapsed;
        }
        return Math.min(elapsed, latestOpenElapsed(totalDwell, millisElapsed));
    }

    private static long latestOpenElapsed(long totalDwell, long millisElapsed) {
        return Math.max(0, doorCloseTime(totalDwell) - 1 - millisElapsed);
    }
}
