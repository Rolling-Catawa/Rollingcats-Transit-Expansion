package cn.jstxjf_.rte.physics;

public final class Lever {

    public static final double SPEED_PER_SECOND = 0.5;
    public static final double TAP_STEP = 0.05;
    public static final double DETENT_SECONDS = 0.3;
    public static final double HOLD_DELAY_SECONDS = 0.25;

    private final double min;
    private final double max;
    private final double[] detents;
    private final int emergencyDirection;
    private double value;
    private boolean emergency;
    private double pauseRemaining;

    public Lever(double min, double max, double[] detents, int emergencyDirection) {
        this.min = min;
        this.max = max;
        this.detents = detents.clone();
        this.emergencyDirection = Integer.signum(emergencyDirection);
    }

    public void press(int direction) {
        final int step = Integer.signum(direction);
        if (step == 0) {
            return;
        }
        if (emergency) {
            if (step == -emergencyDirection) {
                emergency = false;
            }
            return;
        }
        if (emergencyDirection != 0 && step == emergencyDirection && value == brakeEnd()) {
            emergency = true;
            return;
        }
        pauseRemaining = 0;
        move(step * TAP_STEP, false);
    }

    public void hold(int direction, double heldSeconds, double seconds) {
        final int step = Integer.signum(direction);
        if (step == 0 || emergency || heldSeconds < HOLD_DELAY_SECONDS || seconds <= 0) {
            return;
        }
        double available = seconds;
        if (pauseRemaining > 0) {
            if (pauseRemaining >= available) {
                pauseRemaining -= available;
                return;
            }
            available -= pauseRemaining;
            pauseRemaining = 0;
        }
        move(step * available * SPEED_PER_SECOND, true);
    }

    public double value() {
        return value;
    }

    public boolean emergency() {
        return emergency;
    }

    public void set(double value, boolean emergency) {
        this.value = clamp(value);
        this.emergency = emergencyDirection != 0 && emergency;
        if (this.emergency) {
            this.value = brakeEnd();
        }
        pauseRemaining = 0;
    }

    private void move(double delta, boolean pauseAtDetent) {
        final double start = value;
        double target = clamp(start + delta);
        for (final double detent : detents) {
            final boolean crosses = start != detent && (start < detent ? target >= detent : target <= detent);
            if (crosses && Math.abs(detent - start) <= Math.abs(target - start)) {
                target = detent;
                if (pauseAtDetent) {
                    pauseRemaining = DETENT_SECONDS;
                }
            }
        }
        value = target;
    }

    private double brakeEnd() {
        return emergencyDirection < 0 ? min : max;
    }

    private double clamp(double raw) {
        return Math.max(min, Math.min(max, raw));
    }
}
