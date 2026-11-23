package cn.jstxjf_.rte.physics;

import com.google.gson.JsonObject;

public record TrainPhysicsProfile(Double carMassTonnes, Integer poweredCars, Double tractionKiloNewtons, Double powerKiloWatts,
                                  Double serviceBrake, Double emergencyBrake, Double davisA, Double davisB, Double davisC,
                                  Double curveFactor) {

    public static final TrainPhysicsProfile AUTO = new TrainPhysicsProfile(null, null, null, null, null, null, null, null, null, null);
    public static final double EMERGENCY_RATIO = 1.4;
    private static final double MASS_PER_METRE_TONNES = 1.6;

    public TrainPhysicsProfile sanitized() {
        return new TrainPhysicsProfile(positive(carMassTonnes), poweredCars == null || poweredCars < 0 ? null : poweredCars,
            positive(tractionKiloNewtons), positive(powerKiloWatts), positive(serviceBrake), positive(emergencyBrake),
            nonNegative(davisA), nonNegative(davisB), nonNegative(davisC), nonNegative(curveFactor));
    }

    public Resolved resolve(int cars, double totalLength, double depotAcceleration, double depotDeceleration, double maxSpeed) {
        final TrainPhysicsProfile clean = sanitized();
        final int count = Math.max(1, cars);
        final double carMass = clean.carMassTonnes != null ? clean.carMassTonnes * 1000 : Math.max(1, totalLength) * MASS_PER_METRE_TONNES * 1000 / count;
        final int powered = clean.poweredCars == null ? count : Math.min(clean.poweredCars, count);
        final TrainDynamics.Consist base = TrainDynamics.Consist.fromMass(count, powered, carMass, depotAcceleration, maxSpeed);
        final double traction = clean.tractionKiloNewtons != null ? clean.tractionKiloNewtons * 1000 : base.tractionPerPoweredCar();
        final double power = clean.powerKiloWatts != null ? clean.powerKiloWatts * 1000
            : clean.tractionKiloNewtons != null ? traction * Math.max(1, maxSpeed * TrainDynamics.Consist.BASE_SPEED_SHARE) : base.powerPerPoweredCar();
        final TrainDynamics.Consist consist = new TrainDynamics.Consist(base.cars(), base.poweredCars(), base.carMass(), traction, power,
            or(clean.davisA, base.davisA()), or(clean.davisB, base.davisB()), or(clean.davisC, base.davisC()), or(clean.curveFactor, base.curveFactor()));
        final double service = or(clean.serviceBrake, depotDeceleration);
        return new Resolved(consist, service, or(clean.emergencyBrake, service * EMERGENCY_RATIO));
    }

    public JsonObject toJson() {
        final JsonObject json = new JsonObject();
        put(json, "carMassTonnes", carMassTonnes);
        if (poweredCars != null) {
            json.addProperty("poweredCars", poweredCars);
        }
        put(json, "tractionKiloNewtons", tractionKiloNewtons);
        put(json, "powerKiloWatts", powerKiloWatts);
        put(json, "serviceBrake", serviceBrake);
        put(json, "emergencyBrake", emergencyBrake);
        put(json, "davisA", davisA);
        put(json, "davisB", davisB);
        put(json, "davisC", davisC);
        put(json, "curveFactor", curveFactor);
        return json;
    }

    public static TrainPhysicsProfile fromJson(JsonObject json) {
        return new TrainPhysicsProfile(number(json, "carMassTonnes"),
            json.has("poweredCars") && json.get("poweredCars").isJsonPrimitive() ? json.get("poweredCars").getAsInt() : null,
            number(json, "tractionKiloNewtons"), number(json, "powerKiloWatts"), number(json, "serviceBrake"),
            number(json, "emergencyBrake"), number(json, "davisA"), number(json, "davisB"), number(json, "davisC"),
            number(json, "curveFactor")).sanitized();
    }

    private static void put(JsonObject json, String key, Double value) {
        if (value != null) {
            json.addProperty(key, value);
        }
    }

    private static Double number(JsonObject json, String key) {
        return json.has(key) && json.get(key).isJsonPrimitive() && json.get(key).getAsJsonPrimitive().isNumber() ? json.get(key).getAsDouble() : null;
    }

    private static Double positive(Double value) {
        return value == null || !Double.isFinite(value) || value <= 0 ? null : value;
    }

    private static Double nonNegative(Double value) {
        return value == null || !Double.isFinite(value) || value < 0 ? null : value;
    }

    private static double or(Double value, double fallback) {
        return value == null ? fallback : value;
    }

    public record Resolved(TrainDynamics.Consist consist, double serviceBrake, double emergencyBrake) {
    }
}
