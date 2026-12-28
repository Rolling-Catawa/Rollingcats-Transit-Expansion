package cn.jstxjf_.rte.physics;

public final class HandleControl {

    public static final int POWER = 10;
    public static final int BRAKE = 11;
    public static final int HANDLE_MODE = 12;
    public static final int EMERGENCY_VALUE = 101;

    private HandleControl() {
    }

    public static HandleState apply(HandleState current, int mode, int value, double speed) {
        return switch (mode) {
            case POWER -> {
                final double power = value / 100.0;
                final boolean keepsBrake = current.expert() || power <= 0;
                yield new HandleState(current.expert(), power, keepsBrake ? current.brake() : 0, keepsBrake && current.emergency());
            }
            case BRAKE -> {
                final boolean emergency = value >= EMERGENCY_VALUE;
                final double brake = emergency ? 1 : value / 100.0;
                yield new HandleState(current.expert(), current.expert() || brake <= 0 ? current.power() : 0, brake, emergency);
            }
            case HANDLE_MODE -> speed == 0 ? current.withExpert(value != 0) : current;
            default -> current;
        };
    }
}
