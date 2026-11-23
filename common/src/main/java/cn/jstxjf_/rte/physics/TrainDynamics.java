package cn.jstxjf_.rte.physics;

public final class TrainDynamics {

    public static final int MAX_POWER_NOTCH = 5;
    public static final int MAX_BRAKE_NOTCH = 7;
    public static final int EMERGENCY = -MAX_BRAKE_NOTCH - 1;
    public static final double GRAVITY = 9.81;
    public static final double SERVICE_BRAKE = 1.0;
    public static final double EMERGENCY_BRAKE = 1.4;
    public static final double DEFAULT_CURVE_FACTOR = 0.6;
    private static final double CURVE_OFFSET = 55;
    private static final double MIN_CURVE_RADIUS = 60;
    private static final double POWER_SPEED_FLOOR = 0.5;

    private TrainDynamics() {
    }

    public static double step(Consist consist, double speed, int notch, double grade, double curveRadius, double seconds) {
        final double share = notch > 0 ? Math.min(notch, MAX_POWER_NOTCH) / (double) MAX_POWER_NOTCH : 0;
        return step(consist, speed, share, brakeDeceleration(notch), grade, curveRadius, seconds);
    }

    public static double step(Consist consist, double speed, double powerShare, double brakeDeceleration, double grade, double curveRadius, double seconds) {
        final double mass = consist.mass();
        if (mass <= 0 || seconds <= 0) {
            return speed;
        }
        final double gradeForce = -mass * GRAVITY * grade;
        final double traction = traction(consist, Math.abs(speed), powerShare);
        final double brake = Math.max(0, brakeDeceleration) * mass;
        final double rolling = consist.davisA() + curveResistance(consist.curveFactor(), curveRadius) * mass;

        if (speed == 0) {
            final double drive = traction + gradeForce;
            final double hold = brake + rolling;
            if (Math.abs(drive) <= hold) {
                return 0;
            }
            final double net = drive - Math.signum(drive) * hold;
            return net / mass * seconds;
        }

        final double direction = Math.signum(speed);
        final double magnitude = Math.abs(speed);
        final double resistance = rolling + consist.davisB() * magnitude + consist.davisC() * magnitude * magnitude;
        final double net = traction * direction + gradeForce - direction * (resistance + brake);
        final double next = speed + net / mass * seconds;
        if (Math.signum(next) != direction) {
            final double driveAtRest = traction * direction + gradeForce;
            return Math.abs(driveAtRest) > brake + rolling && Math.signum(driveAtRest) != direction ? next : 0;
        }
        return next;
    }

    public static double traction(Consist consist, double speed, double share) {
        if (share <= 0 || consist.poweredCars() <= 0) {
            return 0;
        }
        final double perCar = Math.min(consist.tractionPerPoweredCar(), consist.powerPerPoweredCar() / Math.max(speed, POWER_SPEED_FLOOR));
        return perCar * consist.poweredCars() * share;
    }

    public static double brakeDeceleration(int notch) {
        if (notch >= 0) {
            return 0;
        }
        if (notch <= EMERGENCY) {
            return EMERGENCY_BRAKE;
        }
        return SERVICE_BRAKE * -notch / MAX_BRAKE_NOTCH;
    }

    private static double curveResistance(double factor, double radius) {
        if (!(radius < 1e6)) {
            return 0;
        }
        return factor / (Math.max(radius, MIN_CURVE_RADIUS) - CURVE_OFFSET);
    }

    public record Consist(int cars, int poweredCars, double carMass, double tractionPerPoweredCar, double powerPerPoweredCar,
                          double davisA, double davisB, double davisC, double curveFactor) {

        public Consist(int cars, int poweredCars, double carMass, double tractionPerPoweredCar, double powerPerPoweredCar,
                       double davisA, double davisB, double davisC) {
            this(cars, poweredCars, carMass, tractionPerPoweredCar, powerPerPoweredCar, davisA, davisB, davisC, DEFAULT_CURVE_FACTOR);
        }

        private static final double MASS_PER_METRE = 1600;
        private static final double DAVIS_A_PER_KG = 0.012;
        private static final double DAVIS_B_PER_KG = 0.0002;
        private static final double DAVIS_C_BASE = 6;
        private static final double DAVIS_C_PER_CAR = 0.6;
        public static final double BASE_SPEED_SHARE = 0.45;

        public static Consist fromSettings(int cars, int poweredCars, double totalLength, double acceleration, double maxSpeed) {
            final int count = Math.max(1, cars);
            return fromMass(count, poweredCars, Math.max(1, totalLength) * MASS_PER_METRE / count, acceleration, maxSpeed);
        }

        public static Consist fromMass(int cars, int poweredCars, double carMass, double acceleration, double maxSpeed) {
            final int count = Math.max(1, cars);
            final int powered = Math.max(0, Math.min(poweredCars, count));
            final double mass = carMass * count;
            final double davisA = DAVIS_A_PER_KG * mass;
            final double tractionPerCar = powered == 0 ? 0 : (acceleration * mass + davisA) / powered;
            final double baseSpeed = Math.max(1, maxSpeed * BASE_SPEED_SHARE);
            return new Consist(count, powered, carMass, tractionPerCar, tractionPerCar * baseSpeed,
                davisA, DAVIS_B_PER_KG * mass, DAVIS_C_BASE + DAVIS_C_PER_CAR * count);
        }

        public double mass() {
            return cars * carMass;
        }
    }
}
