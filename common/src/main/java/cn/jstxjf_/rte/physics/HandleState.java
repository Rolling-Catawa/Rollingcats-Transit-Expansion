package cn.jstxjf_.rte.physics;

public record HandleState(boolean expert, double power, double brake, boolean emergency) {

    public static final HandleState NEUTRAL = new HandleState(false, 0, 0, false);

    private static final int PERCENT_MASK = 0x7F;
    private static final int POWER_SHIFT = 3;
    private static final int BRAKE_SHIFT = 10;

    public HandleState {
        power = clamp(power);
        brake = clamp(brake);
    }

    public static HandleState fromLegacy(double powerShare, double brakeDeceleration, double serviceBrake, double emergencyBrake) {
        if (brakeDeceleration > serviceBrake + 1e-9) {
            return new HandleState(false, 0, 1, true);
        }
        final double brake = serviceBrake > 0 ? brakeDeceleration / serviceBrake : 0;
        return new HandleState(false, brake > 0 ? 0 : powerShare, brake, false);
    }

    public HandleState withExpert(boolean value) {
        if (value == expert) {
            return this;
        }
        if (value) {
            return new HandleState(true, power, brake, emergency);
        }
        final double combined = combined();
        return new HandleState(false, Math.max(combined, 0), Math.max(-combined, 0), emergency);
    }

    public double combined() {
        return power - brake;
    }

    public int legacyNotch() {
        if (emergency) {
            return TrainDynamics.EMERGENCY;
        }
        if (brake > 0) {
            return -Math.max(1, Math.min(TrainDynamics.MAX_BRAKE_NOTCH, (int) Math.round(brake * TrainDynamics.MAX_BRAKE_NOTCH)));
        }
        if (power > 0) {
            return Math.max(1, Math.min(TrainDynamics.MAX_POWER_NOTCH, (int) Math.round(power * TrainDynamics.MAX_POWER_NOTCH)));
        }
        return 0;
    }

    public static int encode(int cabEnd, HandleState state) {
        return (cabEnd < 0 ? 1 : 0)
            | (state.expert ? 2 : 0)
            | (state.emergency ? 4 : 0)
            | (percent(state.power) << POWER_SHIFT)
            | (percent(state.brake) << BRAKE_SHIFT);
    }

    public static int cabEnd(int encoded) {
        return (encoded & 1) == 1 ? -1 : 1;
    }

    public static HandleState decode(int encoded) {
        return new HandleState((encoded & 2) != 0,
            ((encoded >> POWER_SHIFT) & PERCENT_MASK) / 100.0,
            ((encoded >> BRAKE_SHIFT) & PERCENT_MASK) / 100.0,
            (encoded & 4) != 0);
    }

    private static int percent(double value) {
        return (int) Math.round(clamp(value) * 100);
    }

    private static double clamp(double value) {
        return Double.isNaN(value) ? 0 : Math.max(0, Math.min(1, value));
    }
}
