package cn.jstxjf_.rte.physics;

public final class LineVoltage {

    public static final LineVoltage METRO = new LineVoltage(1500, 0.03);
    public static final LineVoltage MAINLINE = new LineVoltage(27500, 3);

    private static final double EFFICIENCY = 0.85;
    private static final double REGENERATIVE_SHARE = 0.6;
    private static final double REGENERATION_FULL_SPEED = 10 / 3.6;
    private static final double LOWEST_RATIO = 0.67;
    private static final double HIGHEST_RATIO = 1.2;

    private final double noLoad;
    private final double resistance;

    private LineVoltage(double noLoad, double resistance) {
        this.noLoad = noLoad;
        this.resistance = resistance;
    }

    public static double power(double tractionN, double brakeN, double speedKph) {
        final double speed = Math.abs(speedKph) / 3.6;
        final double traction = Double.isFinite(tractionN) ? Math.max(0, tractionN) * speed / EFFICIENCY : 0;
        final double fade = Math.min(1, speed / REGENERATION_FULL_SPEED);
        final double regenerated = Double.isFinite(brakeN) ? Math.max(0, brakeN) * speed * EFFICIENCY * REGENERATIVE_SHARE * fade : 0;
        return traction - regenerated;
    }

    public double voltage(double power) {
        if (!Double.isFinite(power)) {
            return noLoad;
        }
        final double root = noLoad * noLoad - 4 * resistance * power;
        final double voltage = root <= 0 ? noLoad / 2 : (noLoad + Math.sqrt(root)) / 2;
        return Math.max(noLoad * LOWEST_RATIO, Math.min(noLoad * HIGHEST_RATIO, voltage));
    }

    public double current(double power) {
        return power / voltage(power);
    }
}
