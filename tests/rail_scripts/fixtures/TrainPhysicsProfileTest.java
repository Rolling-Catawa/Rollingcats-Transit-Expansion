import cn.jstxjf_.rte.physics.TrainDynamics;
import cn.jstxjf_.rte.physics.TrainPhysicsProfile;

public class TrainPhysicsProfileTest {

    public static void main(String[] args) {
        final TrainPhysicsProfile.Resolved auto = TrainPhysicsProfile.AUTO.resolve(6, 120, 1.0, 1.2, 25);
        final TrainDynamics.Consist expected = TrainDynamics.Consist.fromSettings(6, 6, 120, 1.0, 25);
        check(auto.consist().equals(expected), "an empty profile uses the values derived from the depot settings");
        check(auto.serviceBrake() == 1.2, "an empty profile brakes at the depot deceleration");
        check(auto.emergencyBrake() > auto.serviceBrake(), "emergency braking is stronger than service braking by default");

        final TrainPhysicsProfile custom = new TrainPhysicsProfile(40.0, 4, 80.0, 900.0, 0.9, 1.5, 3000.0, 40.0, 9.0, 0.8);
        final TrainPhysicsProfile.Resolved resolved = custom.resolve(6, 120, 1.0, 1.2, 25);
        check(resolved.consist().carMass() == 40000, "car mass is given in tonnes");
        check(resolved.consist().poweredCars() == 4, "the powered car count can be set");
        check(resolved.consist().tractionPerPoweredCar() == 80000, "traction is given in kilonewtons per powered car");
        check(resolved.consist().powerPerPoweredCar() == 900000, "power is given in kilowatts per powered car");
        check(resolved.serviceBrake() == 0.9 && resolved.emergencyBrake() == 1.5, "both brake rates can be set");
        check(resolved.consist().davisA() == 3000 && resolved.consist().davisB() == 40 && resolved.consist().davisC() == 9, "all three running resistance terms can be set");
        check(resolved.consist().curveFactor() == 0.8, "the curve resistance factor can be set");

        final TrainPhysicsProfile partial = new TrainPhysicsProfile(50.0, null, null, null, null, null, null, null, null, null);
        final TrainPhysicsProfile.Resolved heavier = partial.resolve(6, 120, 1.0, 1.2, 25);
        check(heavier.consist().carMass() == 50000, "one value can be set while the rest stay automatic");
        check(Math.abs(TrainDynamics.step(heavier.consist(), 0, 1.0, 0, 0, 1e9, 1.0) - 1.0) < 0.15, "automatic traction follows the chosen mass so the depot acceleration still holds");

        final TrainPhysicsProfile tooMany = new TrainPhysicsProfile(null, 9, null, null, null, null, null, null, null, null);
        check(tooMany.resolve(6, 120, 1.0, 1.2, 25).consist().poweredCars() == 6, "there cannot be more powered cars than cars");
        final TrainPhysicsProfile broken = new TrainPhysicsProfile(-5.0, -1, Double.NaN, -3.0, -1.0, Double.POSITIVE_INFINITY, -1.0, null, null, -2.0);
        check(broken.sanitized().equals(new TrainPhysicsProfile(null, null, null, null, null, null, null, null, null, null)), "negative or non-finite values fall back to automatic");
        check(new TrainPhysicsProfile(null, 0, null, null, null, null, null, null, null, null).sanitized().poweredCars() == 0, "zero powered cars is allowed for unpowered stock");

        check(TrainPhysicsProfile.fromJson(custom.toJson()).equals(custom), "a profile survives a round trip through JSON");
        check(TrainPhysicsProfile.fromJson(TrainPhysicsProfile.AUTO.toJson()).equals(TrainPhysicsProfile.AUTO), "an empty profile survives a round trip through JSON");
        check(TrainPhysicsProfile.fromJson(new com.google.gson.JsonObject()).equals(TrainPhysicsProfile.AUTO), "missing fields read as automatic");
        final TrainPhysicsProfile edited = TrainPhysicsProfile.AUTO.with("mass", "42").with("powered", "3").with("brake", "0.8").with("davisC", "11");
        check(edited.carMassTonnes() == 42 && edited.poweredCars() == 3 && edited.serviceBrake() == 0.8 && edited.davisC() == 11, "settings can be changed one at a time by name");
        check(edited.with("mass", "auto").carMassTonnes() == null, "auto clears a setting");
        check(edited.with("nonsense", "1") == null, "an unknown setting name is rejected");
        check(edited.with("mass", "heavy") == null, "a value that is not a number is rejected");
        check(edited.with("mass", "-3") == null, "a value outside the allowed range is rejected");
        check(TrainPhysicsProfile.KEYS.size() == 10, "every setting has a name");

        final java.util.Map<Long, TrainPhysicsProfile> book = new java.util.HashMap<>();
        book.put(12L, custom);
        book.put(-7L, partial);
        check(TrainPhysicsProfile.bookFromJson(TrainPhysicsProfile.bookToJson(book)).equals(book), "a whole table of profiles survives a round trip through JSON");
        check(TrainPhysicsProfile.bookFromJson("not json").isEmpty(), "a damaged table reads as empty");
        check(TrainPhysicsProfile.bookFromJson(TrainPhysicsProfile.bookToJson(java.util.Map.of(5L, TrainPhysicsProfile.AUTO))).isEmpty(), "empty profiles are not stored");
        System.out.println("TrainPhysicsProfileTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
