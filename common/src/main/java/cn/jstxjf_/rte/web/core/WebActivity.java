package cn.jstxjf_.rte.web.core;

import java.util.concurrent.atomic.AtomicLong;

public final class WebActivity {

    private static final long NEVER = Long.MIN_VALUE;

    private final long idleAfterMillis;
    private final AtomicLong lastUse = new AtomicLong(NEVER);

    public WebActivity(long idleAfterMillis) {
        this.idleAfterMillis = idleAfterMillis;
    }

    public void touch(long now) {
        lastUse.accumulateAndGet(now, Math::max);
    }

    public boolean isActive(long now) {
        final long last = lastUse.get();
        return last != NEVER && now - last <= idleAfterMillis;
    }

    public void clear() {
        lastUse.set(NEVER);
    }
}
