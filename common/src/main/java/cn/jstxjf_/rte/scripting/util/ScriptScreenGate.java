package cn.jstxjf_.rte.scripting.util;

public final class ScriptScreenGate {

    public static final long WINDOW_MILLIS = 3000;
    public static final ScriptScreenGate CLIENT = new ScriptScreenGate();

    private long interactionMillis = Long.MIN_VALUE;

    public synchronized void noteInteraction(long nowMillis) {
        interactionMillis = nowMillis;
    }

    public synchronized boolean mayOpen(long nowMillis) {
        return interactionMillis != Long.MIN_VALUE && nowMillis >= interactionMillis && nowMillis - interactionMillis <= WINDOW_MILLIS;
    }

    public synchronized void consume() {
        interactionMillis = Long.MIN_VALUE;
    }
}
