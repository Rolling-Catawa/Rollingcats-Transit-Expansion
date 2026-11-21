package cn.jstxjf_.rte.web.core;

public final class RailDeduplicator {

    private RailDeduplicator() {
    }

    public static String key(long ax, long ay, long az, long bx, long by, long bz) {
        final String first = ax + "," + ay + "," + az;
        final String second = bx + "," + by + "," + bz;
        final boolean ordered = ax < bx || ax == bx && (ay < by || ay == by && az <= bz);
        return ordered ? first + "|" + second : second + "|" + first;
    }
}
