package cn.jstxjf_.rte.physics;

public final class HudRules {

    public static final int OVERSPEED_COLOR = 0xFFE04848;
    public static final int NORMAL_COLOR = 0xFFFFFFFF;
    public static final double BLINK_DISTANCE = 300;

    private HudRules() {
    }

    public static int speedColor(double speedKph, double limitKph) {
        return Double.isFinite(limitKph) && limitKph > 0 && speedKph > limitKph ? OVERSPEED_COLOR : NORMAL_COLOR;
    }

    public static boolean nextLimitWarns(double limitKph, double nextLimitKph, double distance) {
        return Double.isFinite(nextLimitKph) && Double.isFinite(distance) && (!Double.isFinite(limitKph) || nextLimitKph < limitKph);
    }

    public static boolean blinks(double distance) {
        return Double.isFinite(distance) && distance < BLINK_DISTANCE;
    }
}
