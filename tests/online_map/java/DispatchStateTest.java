import cn.jstxjf_.rte.web.core.DispatchState;

import java.util.List;
import java.util.Map;

public class DispatchStateTest {

    public static void main(String[] args) {
        final DispatchState state = new DispatchState();
        check(!state.isHeld(1, 0), "not held initially");
        state.hold(1, 100, DispatchState.INDEFINITE);
        check(state.isHeld(1, 1_000_000), "indefinite hold");
        state.hold(1, 500, 2000);
        check(state.holdOf(1).since() == 100, "re-hold keeps start time");
        check(state.isHeld(1, 1999), "timed hold active");
        check(!state.isHeld(1, 2000), "timed hold expires");
        check(state.holdOf(1) == null, "expired hold removed");

        state.stop(2, 0);
        check(state.blocksDeparture(2, 0), "stop blocks departure");
        check(state.trainLimitMetersPerMillisecond(2) == 0, "stopped train limit zero");
        check(state.resume(2) && !state.blocksDeparture(2, 0), "resume");

        check(Double.isNaN(state.trainLimitMetersPerMillisecond(3)), "no limit");
        state.setTrainLimit(3, 72);
        check(Math.abs(state.trainLimitMetersPerMillisecond(3) - 0.02) < 1e-12, "72 km/h is 0.02 m/ms");
        check((state.flags(3, 0) & DispatchState.FLAG_LIMITED) != 0, "limited flag");

        state.setSectionLimit("r1", 36);
        check(Math.abs(state.sectionLimitMetersPerMillisecond("r1") - 0.01) < 1e-12, "section limit");
        check(Double.isNaN(state.sectionLimitMetersPerMillisecond("r2")), "other rail unlimited");
        check(Double.isNaN(state.sectionLimitMetersPerMillisecond(null)), "null rail");
        state.block("r9", 5);
        check(state.isBlocked("r9") && !state.isBlocked("r1") && !state.isBlocked(null), "block");

        state.skip(4, 7);
        check(state.skipIndex(4) == 7 && state.skipIndex(5) == -1, "skip index");
        final long before = state.version();
        state.hold(6, 0, DispatchState.INDEFINITE);
        check(state.version() > before, "version advances");

        final String json = state.toJson();
        final DispatchState restored = new DispatchState();
        restored.loadJson(json);
        check(restored.isHeld(6, 10), "hold restored");
        check(restored.isBlocked("r9"), "block restored");
        check(!Double.isNaN(restored.trainLimitKph(3)), "train limit restored");
        check(restored.sectionLimits().get("r1") == 36, "section limit restored");
        state.hold(-1, 0, DispatchState.INDEFINITE);
        final DispatchState negative = new DispatchState();
        negative.loadJson(state.toJson());
        check(negative.isHeld(-1, 0), "unsigned vehicle id round trip");

        state.retainVehicles(List.of(3L));
        check(!state.isHeld(6, 0) && !Double.isNaN(state.trainLimitKph(3)), "retain alive vehicles");
        check(state.isBlocked("r9"), "rails untouched by retain");
        state.forget(3);
        check(Double.isNaN(state.trainLimitKph(3)), "forget vehicle");
        final DispatchState trips = new DispatchState();
        check(!trips.isCustomTrip(9), "no custom trip");
        trips.addCustomTrip(9, new DispatchState.CustomTrip("加开", 1, List.of(2L, 3L), 0));
        check(trips.isCustomTrip(9) && (trips.flags(9, 0) & DispatchState.FLAG_CUSTOM) != 0, "custom flag");
        check(trips.hasCustomTripOnSiding(1) && !trips.hasCustomTripOnSiding(2), "custom trip siding lookup");
        trips.addCustomTrip(10, new DispatchState.CustomTrip("", 2, List.of(2L, 3L), 0, true, 100));
        check(!trips.hasCustomTripOnSiding(2), "platform trips do not reserve their siding");
        trips.forget(10);
        check(!trips.hasVehicleOrders(), "custom trips are not dispatch orders");
        trips.loadJson(trips.toJson());
        check(!trips.isCustomTrip(9), "custom trips are not persisted");
        trips.addCustomTrip(9, new DispatchState.CustomTrip("", 1, List.of(2L), 0));
        trips.retainVehicles(List.of(1L));
        check(!trips.isCustomTrip(9), "custom trip dropped with its vehicle");
        trips.addCustomTrip(7, new DispatchState.CustomTrip("", 1, List.of(2L), 1000));
        trips.retainVehicles(List.of(1L), 1000 + DispatchState.CUSTOM_TRIP_GRACE_MS);
        check(trips.isCustomTrip(7), "new custom trip survives before its vehicle is observed");
        trips.retainVehicles(List.of(1L), 1001 + DispatchState.CUSTOM_TRIP_GRACE_MS);
        check(!trips.isCustomTrip(7), "unobserved custom trip dropped after grace");
        trips.addCustomTrip(8, new DispatchState.CustomTrip("", 1, List.of(2L), 0));
        check(!trips.customTripStarted(8), "trip not started yet");
        trips.markCustomTripStarted(8);
        check(trips.customTripStarted(8), "trip started");
        trips.forget(8);
        check(!trips.customTripStarted(8), "forget clears started flag");
        check(trips.customTrips().isEmpty(), "forget removes custom trip");
        final DispatchState yields = new DispatchState();
        yields.updateYielding(List.of(1L, 2L), Map.of(1L, 2L), 0);
        yields.updateYielding(List.of(50L), Map.of(), 10);
        check(yields.isYielding(1), "another dimension's update leaves this dimension's yields alone");
        yields.updateYielding(List.of(1L, 2L), Map.of(), 20);
        check(!yields.isYielding(1), "yield released when no longer decided");
        yields.updateYielding(List.of(1L, 2L), Map.of(1L, 2L), 100);
        yields.updateYielding(List.of(1L, 2L), Map.of(1L, 2L), 100 + cn.jstxjf_.rte.web.core.YieldRules.MAX_YIELD_MS + 1);
        check(!yields.isYielding(1), "yield capped");
        yields.updateYielding(List.of(1L, 2L), Map.of(1L, 2L), 100 + cn.jstxjf_.rte.web.core.YieldRules.MAX_YIELD_MS + 2);
        check(!yields.isYielding(1), "capped yield stays released while the train is still at that stop");
        final DispatchState once = new DispatchState();
        once.updateYielding(List.of(1L, 2L, 3L), Map.of(1L, 2L), List.of(1L), 0);
        check(once.isYielding(1), "local starts yielding");
        once.updateYielding(List.of(1L, 2L, 3L), Map.of(1L, 3L), List.of(1L), 10);
        check(!once.isYielding(1), "a local yields to only one express per stop");
        once.updateYielding(List.of(1L, 2L, 3L), Map.of(1L, 3L), List.of(1L), 20);
        check(!once.isYielding(1), "the local stays released while still at that stop");
        once.updateYielding(List.of(1L, 2L, 3L), Map.of(), List.of(), 30);
        once.updateYielding(List.of(1L, 2L, 3L), Map.of(1L, 3L), List.of(1L), 40);
        check(once.isYielding(1), "the next stop allows a new yield");
        once.updateYielding(List.of(1L, 2L, 3L), Map.of(), List.of(1L), 50);
        once.updateYielding(List.of(1L, 2L, 3L), Map.of(1L, 2L), List.of(1L), 60);
        check(!once.isYielding(1), "after the express passes the local departs instead of waiting for the next one");
        System.out.println("DispatchStateTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
