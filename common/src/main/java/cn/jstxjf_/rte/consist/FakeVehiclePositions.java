package cn.jstxjf_.rte.consist;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class FakeVehiclePositions {

    private static final Map<Long, Object> POSITIONS = new ConcurrentHashMap<>();

    private FakeVehiclePositions() {
    }

    public static boolean isFake(long vehicleId) {
        return !POSITIONS.isEmpty() && POSITIONS.containsKey(vehicleId);
    }

    public static Object get(long vehicleId) {
        return POSITIONS.isEmpty() ? null : POSITIONS.get(vehicleId);
    }

    public static void put(long vehicleId, Object positions) {
        POSITIONS.put(vehicleId, positions);
    }

    public static void remove(long vehicleId) {
        POSITIONS.remove(vehicleId);
    }
}
