package cn.jstxjf_.rte.physics;

public final class BrakeCylinder {

    public static final double APPLY_SECONDS = 2.5;
    public static final double RELEASE_SECONDS = 4.0;
    public static final double EMERGENCY_APPLY_SECONDS = 1.0;
    public static final double POWER_RISE_PER_SECOND = 0.5;

    private BrakeCylinder() {
    }

    public static double pressure(double current, HandleState handle, double seconds) {
        final double target = handle.emergency() ? 1 : handle.brake();
        if (!handle.expert() || seconds <= 0) {
            return handle.expert() ? current : target;
        }
        final double tau = handle.emergency() ? EMERGENCY_APPLY_SECONDS : target > current ? APPLY_SECONDS : RELEASE_SECONDS;
        return target + (current - target) * Math.exp(-seconds / tau);
    }

    public static double power(double current, HandleState handle, double seconds) {
        final double target = handle.emergency() ? 0 : handle.power();
        if (!handle.expert() || target <= current) {
            return target;
        }
        return Math.min(target, current + POWER_RISE_PER_SECOND * Math.max(0, seconds));
    }

    public static double deceleration(double pressure, HandleState handle, double serviceBrake, double emergencyBrake) {
        return Math.max(0, pressure) * (handle.emergency() ? emergencyBrake : serviceBrake);
    }
}
