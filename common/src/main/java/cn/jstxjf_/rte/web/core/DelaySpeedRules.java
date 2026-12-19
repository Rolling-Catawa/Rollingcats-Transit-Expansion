package cn.jstxjf_.rte.web.core;

public final class DelaySpeedRules {

    private static final double NO_SLOWER_SPEED = -1;

    private DelaySpeedRules() {
    }

    public static double upcoming(double sectionSpeed, double dispatchLimit, double delayMultiplier, double currentSpeed) {
        double result = sectionSpeed;
        if (!Double.isNaN(dispatchLimit)) {
            final double scaledLimit = dispatchLimit / Math.max(1, delayMultiplier);
            if (scaledLimit < currentSpeed) {
                result = sectionSpeed >= 0 ? Math.min(sectionSpeed, scaledLimit) : scaledLimit;
            }
        }
        return result >= 0 && result * delayMultiplier >= currentSpeed ? NO_SLOWER_SPEED : result;
    }
}
