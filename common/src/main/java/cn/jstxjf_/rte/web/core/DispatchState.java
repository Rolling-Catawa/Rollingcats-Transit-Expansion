package cn.jstxjf_.rte.web.core;

import org.mtr.libraries.com.google.gson.JsonArray;
import org.mtr.libraries.com.google.gson.JsonElement;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.mtr.libraries.com.google.gson.JsonParser;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class DispatchState {

    public static final long INDEFINITE = Long.MAX_VALUE;
    public static final int FLAG_DWELLING = 1;
    public static final int FLAG_HELD = 2;
    public static final int FLAG_STOPPED = 4;
    public static final int FLAG_SKIP = 8;
    public static final int FLAG_LIMITED = 16;
    public static final int FLAG_CUSTOM = 32;
    public static final int FLAG_DEPOT = 64;
    public static final int FLAG_YIELD = 128;
    private static final double KPH_PER_METERS_PER_MILLISECOND = 3600;

    private final Map<Long, Hold> holds = new ConcurrentHashMap<>();
    private final Map<Long, Integer> skips = new ConcurrentHashMap<>();
    private final Map<Long, Double> trainLimits = new ConcurrentHashMap<>();
    private final Map<Long, Long> stops = new ConcurrentHashMap<>();
    private final Map<String, Double> sectionLimits = new ConcurrentHashMap<>();
    private final Map<String, Long> blocked = new ConcurrentHashMap<>();
    private final Map<Long, CustomTrip> customTrips = new ConcurrentHashMap<>();
    private final java.util.Set<Long> startedTrips = ConcurrentHashMap.newKeySet();
    private final Map<Long, Integer> routePriorities = new ConcurrentHashMap<>();
    private final Map<Long, Yield> yielding = new ConcurrentHashMap<>();
    private final java.util.Set<Long> yieldDone = ConcurrentHashMap.newKeySet();

    public void setRoutePriority(long route, int priority) {
        if (priority <= 0) {
            routePriorities.remove(route);
        } else {
            routePriorities.put(route, priority);
        }
        version.incrementAndGet();
    }

    public int routePriority(long route) {
        final Integer priority = routePriorities.isEmpty() ? null : routePriorities.get(route);
        return priority == null ? 0 : priority;
    }

    public boolean hasRoutePriorities() {
        return !routePriorities.isEmpty();
    }

    public Map<Long, Integer> routePriorities() {
        return Map.copyOf(routePriorities);
    }

    public void updateYielding(Collection<Long> scope, Map<Long, Long> decided, long now) {
        updateYielding(scope, decided, decided.keySet(), now);
    }

    public void updateYielding(Collection<Long> scope, Map<Long, Long> decided, Collection<Long> atPlatform, long now) {
        boolean changed = false;
        for (final Long vehicle : scope) {
            if (!atPlatform.contains(vehicle)) {
                yieldDone.remove(vehicle);
            }
            final Long forVehicle = decided.get(vehicle);
            final Yield previous = yielding.get(vehicle);
            if (forVehicle == null || previous != null && previous.forVehicle() != forVehicle || previous != null && now - previous.since() > YieldRules.MAX_YIELD_MS) {
                if (yielding.remove(vehicle) != null) {
                    yieldDone.add(vehicle);
                    changed = true;
                }
                continue;
            }
            if (previous == null && yieldDone.contains(vehicle)) {
                continue;
            }
            yielding.put(vehicle, new Yield(forVehicle, previous == null ? now : previous.since()));
            changed |= previous == null;
        }
        if (changed) {
            version.incrementAndGet();
        }
    }

    public boolean isYielding(long vehicle) {
        return !yielding.isEmpty() && yielding.containsKey(vehicle);
    }

    public Map<Long, Yield> yielding() {
        return Map.copyOf(yielding);
    }
    private final AtomicLong version = new AtomicLong();

    public long version() {
        return version.get();
    }

    public void addCustomTrip(long vehicle, CustomTrip trip) {
        customTrips.put(vehicle, trip);
        version.incrementAndGet();
    }

    public boolean removeCustomTrip(long vehicle) {
        final boolean removed = customTrips.remove(vehicle) != null;
        if (removed) {
            version.incrementAndGet();
        }
        return removed;
    }

    public void markCustomTripStarted(long vehicle) {
        startedTrips.add(vehicle);
    }

    public boolean customTripStarted(long vehicle) {
        return startedTrips.contains(vehicle);
    }

    public boolean hasCustomTripOnSiding(long siding) {
        if (customTrips.isEmpty()) {
            return false;
        }
        for (final CustomTrip trip : customTrips.values()) {
            if (!trip.fromPlatform() && trip.sidingId() == siding) {
                return true;
            }
        }
        return false;
    }

    public boolean isCustomTrip(long vehicle) {
        return !customTrips.isEmpty() && customTrips.containsKey(vehicle);
    }

    public CustomTrip customTrip(long vehicle) {
        return customTrips.isEmpty() ? null : customTrips.get(vehicle);
    }

    public Map<Long, CustomTrip> customTrips() {
        return Map.copyOf(customTrips);
    }

    public boolean hasVehicleOrders() {
        return !holds.isEmpty() || !stops.isEmpty() || !trainLimits.isEmpty() || !skips.isEmpty() || !yielding.isEmpty();
    }

    public void hold(long vehicle, long now, long until) {
        final Hold previous = holds.get(vehicle);
        holds.put(vehicle, new Hold(previous == null ? now : previous.since(), until));
        version.incrementAndGet();
    }

    public boolean release(long vehicle) {
        final boolean removed = holds.remove(vehicle) != null;
        version.incrementAndGet();
        return removed;
    }

    public boolean isHeld(long vehicle, long now) {
        if (holds.isEmpty()) {
            return false;
        }
        final Hold hold = holds.get(vehicle);
        if (hold == null) {
            return false;
        }
        if (hold.until() <= now) {
            holds.remove(vehicle, hold);
            version.incrementAndGet();
            return false;
        }
        return true;
    }

    public Hold holdOf(long vehicle) {
        return holds.get(vehicle);
    }

    public void stop(long vehicle, long now) {
        stops.putIfAbsent(vehicle, now);
        version.incrementAndGet();
    }

    public boolean resume(long vehicle) {
        final boolean removed = stops.remove(vehicle) != null;
        version.incrementAndGet();
        return removed;
    }

    public boolean isStopped(long vehicle) {
        return !stops.isEmpty() && stops.containsKey(vehicle);
    }

    public boolean blocksDeparture(long vehicle, long now) {
        return isStopped(vehicle) || isHeld(vehicle, now);
    }

    public void setTrainLimit(long vehicle, double kph) {
        trainLimits.put(vehicle, kph);
        version.incrementAndGet();
    }

    public boolean clearTrainLimit(long vehicle) {
        final boolean removed = trainLimits.remove(vehicle) != null;
        version.incrementAndGet();
        return removed;
    }

    public double trainLimitKph(long vehicle) {
        final Double limit = trainLimits.isEmpty() ? null : trainLimits.get(vehicle);
        return limit == null ? Double.NaN : limit;
    }

    public double trainLimitMetersPerMillisecond(long vehicle) {
        if (isStopped(vehicle)) {
            return 0;
        }
        return trainLimitKph(vehicle) / KPH_PER_METERS_PER_MILLISECOND;
    }

    public void skip(long vehicle, int pathIndex) {
        skips.put(vehicle, pathIndex);
        version.incrementAndGet();
    }

    public boolean cancelSkip(long vehicle) {
        final boolean removed = skips.remove(vehicle) != null;
        version.incrementAndGet();
        return removed;
    }

    public int skipIndex(long vehicle) {
        final Integer index = skips.isEmpty() ? null : skips.get(vehicle);
        return index == null ? -1 : index;
    }

    public void setSectionLimit(String rail, double kph) {
        sectionLimits.put(rail, kph);
        version.incrementAndGet();
    }

    public boolean clearSectionLimit(String rail) {
        final boolean removed = sectionLimits.remove(rail) != null;
        version.incrementAndGet();
        return removed;
    }

    public boolean hasSectionLimits() {
        return !sectionLimits.isEmpty();
    }

    public double sectionLimitMetersPerMillisecond(String rail) {
        final Double limit = sectionLimits.isEmpty() || rail == null ? null : sectionLimits.get(rail);
        return limit == null ? Double.NaN : limit / KPH_PER_METERS_PER_MILLISECOND;
    }

    public void block(String rail, long now) {
        blocked.putIfAbsent(rail, now);
        version.incrementAndGet();
    }

    public boolean unblock(String rail) {
        final boolean removed = blocked.remove(rail) != null;
        version.incrementAndGet();
        return removed;
    }

    public boolean hasBlocks() {
        return !blocked.isEmpty();
    }

    public boolean isBlocked(String rail) {
        return !blocked.isEmpty() && rail != null && blocked.containsKey(rail);
    }

    public Map<String, Double> sectionLimits() {
        return Map.copyOf(sectionLimits);
    }

    public Map<String, Long> blockedRails() {
        return Map.copyOf(blocked);
    }

    public Map<Long, Hold> holds() {
        return Map.copyOf(holds);
    }

    public Map<Long, Long> stops() {
        return Map.copyOf(stops);
    }

    public Map<Long, Double> trainLimits() {
        return Map.copyOf(trainLimits);
    }

    public Map<Long, Integer> skips() {
        return Map.copyOf(skips);
    }

    public void forget(long vehicle) {
        holds.remove(vehicle);
        skips.remove(vehicle);
        trainLimits.remove(vehicle);
        stops.remove(vehicle);
        customTrips.remove(vehicle);
        startedTrips.remove(vehicle);
        version.incrementAndGet();
    }

    public static final long CUSTOM_TRIP_GRACE_MS = 30_000;

    public void retainVehicles(Collection<Long> alive) {
        retainVehicles(alive, Long.MAX_VALUE);
    }

    public void retainVehicles(Collection<Long> alive, long now) {
        final boolean changed = holds.keySet().retainAll(alive) | skips.keySet().retainAll(alive) | trainLimits.keySet().retainAll(alive)
            | stops.keySet().retainAll(alive)
            | customTrips.entrySet().removeIf(entry -> !alive.contains(entry.getKey()) && now - entry.getValue().createdAt() > CUSTOM_TRIP_GRACE_MS);
        startedTrips.retainAll(customTrips.keySet());
        yieldDone.retainAll(alive);
        if (changed) {
            version.incrementAndGet();
        }
    }

    public int flags(long vehicle, long now) {
        int flags = 0;
        if (isHeld(vehicle, now)) {
            flags |= FLAG_HELD;
        }
        if (isStopped(vehicle)) {
            flags |= FLAG_STOPPED;
        }
        if (skipIndex(vehicle) >= 0) {
            flags |= FLAG_SKIP;
        }
        if (!Double.isNaN(trainLimitKph(vehicle))) {
            flags |= FLAG_LIMITED;
        }
        if (isCustomTrip(vehicle)) {
            flags |= FLAG_CUSTOM;
        }
        if (isYielding(vehicle)) {
            flags |= FLAG_YIELD;
        }
        return flags;
    }

    public void clear() {
        holds.clear();
        skips.clear();
        trainLimits.clear();
        stops.clear();
        sectionLimits.clear();
        blocked.clear();
        customTrips.clear();
        startedTrips.clear();
        routePriorities.clear();
        yielding.clear();
        yieldDone.clear();
        version.incrementAndGet();
    }

    public String toJson() {
        final JsonObject root = new JsonObject();
        final JsonArray holdArray = new JsonArray();
        holds.forEach((vehicle, hold) -> {
            final JsonObject item = new JsonObject();
            item.addProperty("vehicle", Long.toHexString(vehicle));
            item.addProperty("since", hold.since());
            item.addProperty("until", hold.until());
            holdArray.add(item);
        });
        root.add("holds", holdArray);
        root.add("stops", longMap(stops));
        root.add("trainLimits", doubleMap(trainLimits));
        final JsonObject sections = new JsonObject();
        sectionLimits.forEach(sections::addProperty);
        root.add("sectionLimits", sections);
        final JsonObject blocks = new JsonObject();
        blocked.forEach(blocks::addProperty);
        root.add("blocked", blocks);
        final JsonObject priorities = new JsonObject();
        routePriorities.forEach((route, priority) -> priorities.addProperty(Long.toHexString(route), priority));
        root.add("routePriorities", priorities);
        return root.toString();
    }

    public void loadJson(String json) {
        clear();
        final JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (root.has("holds")) {
            for (final JsonElement element : root.getAsJsonArray("holds")) {
                final JsonObject item = element.getAsJsonObject();
                holds.put(Long.parseUnsignedLong(item.get("vehicle").getAsString(), 16), new Hold(item.get("since").getAsLong(), item.get("until").getAsLong()));
            }
        }
        if (root.has("stops")) {
            root.getAsJsonObject("stops").entrySet().forEach(entry -> stops.put(Long.parseUnsignedLong(entry.getKey(), 16), entry.getValue().getAsLong()));
        }
        if (root.has("trainLimits")) {
            root.getAsJsonObject("trainLimits").entrySet().forEach(entry -> trainLimits.put(Long.parseUnsignedLong(entry.getKey(), 16), entry.getValue().getAsDouble()));
        }
        if (root.has("sectionLimits")) {
            root.getAsJsonObject("sectionLimits").entrySet().forEach(entry -> sectionLimits.put(entry.getKey(), entry.getValue().getAsDouble()));
        }
        if (root.has("routePriorities")) {
            root.getAsJsonObject("routePriorities").entrySet().forEach(entry -> routePriorities.put(Long.parseUnsignedLong(entry.getKey(), 16), entry.getValue().getAsInt()));
        }
        if (root.has("blocked")) {
            root.getAsJsonObject("blocked").entrySet().forEach(entry -> blocked.put(entry.getKey(), entry.getValue().getAsLong()));
        }
        version.incrementAndGet();
    }

    private static JsonObject longMap(Map<Long, Long> map) {
        final JsonObject object = new JsonObject();
        map.forEach((key, value) -> object.addProperty(Long.toHexString(key), value));
        return object;
    }

    private static JsonObject doubleMap(Map<Long, Double> map) {
        final JsonObject object = new JsonObject();
        map.forEach((key, value) -> object.addProperty(Long.toHexString(key), value));
        return object;
    }

    public record Hold(long since, long until) {
    }

    public record Yield(long forVehicle, long since) {
    }

    public record CustomTrip(String label, long sidingId, java.util.List<Long> stops, long createdAt, boolean fromPlatform, double finishDistance) {

        public CustomTrip(String label, long sidingId, java.util.List<Long> stops, long createdAt) {
            this(label, sidingId, stops, createdAt, false, Double.NaN);
        }
    }
}
