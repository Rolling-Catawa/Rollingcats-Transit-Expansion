package cn.jstxjf_.rte.physics;

public final class SendThrottle {

    public static final long MIN_INTERVAL_MILLIS = 100;

    private boolean sentAny;
    private int lastSent;
    private long lastTime;
    private Integer pending;

    public boolean offer(int value, long nowMillis) {
        if (sentAny && value == lastSent) {
            pending = null;
            return false;
        }
        if (sentAny && nowMillis - lastTime < MIN_INTERVAL_MILLIS) {
            pending = value;
            return false;
        }
        mark(value, nowMillis);
        return true;
    }

    public Integer flush(long nowMillis) {
        if (pending == null || nowMillis - lastTime < MIN_INTERVAL_MILLIS) {
            return null;
        }
        final int value = pending;
        mark(value, nowMillis);
        return value;
    }

    public Integer force(int value) {
        if (sentAny && value == lastSent) {
            pending = null;
            return null;
        }
        mark(value, lastTime);
        return value;
    }

    public void reset(int value) {
        sentAny = true;
        lastSent = value;
        lastTime = Long.MIN_VALUE / 2;
        pending = null;
    }

    private void mark(int value, long nowMillis) {
        sentAny = true;
        lastSent = value;
        lastTime = nowMillis;
        pending = null;
    }
}
