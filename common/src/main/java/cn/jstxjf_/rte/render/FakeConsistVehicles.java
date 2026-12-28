package cn.jstxjf_.rte.render;

import cn.jstxjf_.rte.mixin.VehicleAccessor;
import cn.jstxjf_.rte.consist.FakeVehiclePositions;
import net.minecraft.client.Minecraft;
import org.mtr.core.data.PathData;
import org.mtr.core.data.Position;
import org.mtr.core.data.TransportMode;
import org.mtr.core.data.Vehicle;
import org.mtr.core.data.VehicleCar;
import org.mtr.core.data.VehicleExtraData;
import org.mtr.core.operation.VehicleUpdate;
import org.mtr.core.tool.Angle;
import org.mtr.core.tool.Vector;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArraySet;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectObjectImmutablePair;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.data.VehicleExtension;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class FakeConsistVehicles {

    private static final double MILLIS_PER_SECOND = 1000;
    private static final double SYNC_TICKS = 4;
    private static final long SPEED_HOLD_MILLIS = 450;
    private static final Map<Long, Fake> FAKES = new HashMap<>();
    private static java.lang.reflect.Field oldSpeedField;
    private static boolean oldSpeedMissing;
    private static java.lang.reflect.Field doorValueField;
    private static java.lang.reflect.Field oldDoorValueField;
    private static java.lang.reflect.Field doorCooldownField;
    private static boolean doorFieldsMissing;
    private static boolean failureLogged;
    private static boolean disabled;

    private FakeConsistVehicles() {
    }

    public static ObjectArraySet<VehicleExtension> merge(ObjectArraySet<VehicleExtension> real) {
        if (disabled) {
            return real;
        }
        try {
            refresh();
            if (FAKES.isEmpty()) {
                return real;
            }
            final ObjectArraySet<VehicleExtension> merged = new ObjectArraySet<>(real);
            for (final Fake fake : FAKES.values()) {
                merged.add(fake.vehicle);
            }
            return merged;
        } catch (Throwable e) {
            disabled = true;
            if (!failureLogged) {
                failureLogged = true;
                cn.jstxjf_.rte.RTE.LOGGER.warn("[FreeConsist] model rendering unavailable, falling back to outlines", e);
            }
            try {
                clear();
            } catch (Throwable ignored) {
                FAKES.clear();
            }
            return real;
        }
    }

    public static long consistOf(VehicleExtension vehicle) {
        if (vehicle == null) {
            return 0;
        }
        for (final Map.Entry<Long, Fake> entry : FAKES.entrySet()) {
            if (entry.getValue().vehicle == vehicle) {
                return entry.getKey();
            }
        }
        return 0;
    }

    public static boolean hasModel(long consistId) {
        return !disabled && FAKES.containsKey(consistId);
    }

    public static double doorValue(long consistId, int car, boolean left) {
        final Fake fake = FAKES.get(consistId);
        if (fake == null || car < 0 || car >= fake.leftDoor.length) {
            return 0;
        }
        return left ? fake.leftDoor[car] : fake.rightDoor[car];
    }

    public static void beginCarDoor(VehicleExtension vehicle, int car) {
        final long consistId = consistOf(vehicle);
        if (consistId == 0) {
            return;
        }
        final Fake fake = FAKES.get(consistId);
        if (fake == null || car < 0 || car >= fake.leftDoor.length) {
            return;
        }
        final double prev = Math.max(fake.prevLeftDoor[car], fake.prevRightDoor[car]);
        final double curr = Math.max(fake.leftDoor[car], fake.rightDoor[car]);
        setDoorValue(vehicle, prev, curr);
    }

    public static void endCarDoor(VehicleExtension vehicle) {
        final long consistId = consistOf(vehicle);
        if (consistId == 0) {
            return;
        }
        final Fake fake = FAKES.get(consistId);
        if (fake != null) {
            setDoorValue(vehicle, fake.prevDoorValue, fake.doorValue);
        }
    }

    private static void refresh() {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.level.dimension().location().toString().equals(FreeConsistClient.dimension())) {
            clear();
            return;
        }
        final MinecraftClientData data = MinecraftClientData.getInstance();
        final Set<Long> alive = new HashSet<>();
        for (final FreeConsistClient.View view : FreeConsistClient.views()) {
            final List<VehicleCar> cars = cars(data, view);
            if (cars == null) {
                continue;
            }
            final String signature = signature(view);
            Fake fake = FAKES.get(view.id());
            if (fake == null || !fake.signature.equals(signature)) {
                if (fake != null) {
                    FakeVehiclePositions.remove(fake.vehicle.getId());
                }
                fake = new Fake(create(data, cars), signature, cars);
                FAKES.put(view.id(), fake);
            }
            final Object positions = positions(view, fake.cars);
            if (positions == null) {
                continue;
            }
            FakeVehiclePositions.put(fake.vehicle.getId(), positions);
            fake.updateSpeed(Math.abs(view.speed()) / MILLIS_PER_SECOND);
            fake.updateDoors(view);
            alive.add(view.id());
        }
        FAKES.entrySet().removeIf(entry -> {
            if (alive.contains(entry.getKey())) {
                return false;
            }
            FakeVehiclePositions.remove(entry.getValue().vehicle.getId());
            return true;
        });
    }

    private static void clear() {
        for (final Fake fake : FAKES.values()) {
            FakeVehiclePositions.remove(fake.vehicle.getId());
        }
        FAKES.clear();
    }

    private static List<VehicleCar> cars(MinecraftClientData data, FreeConsistClient.View view) {
        final List<VehicleCar> cars = new ArrayList<>(view.cars());
        for (int i = 0; i < view.cars(); i++) {
            final FreeConsistClient.Definition definition = FreeConsistClient.definition(view.id(), i);
            if (definition == null) {
                return null;
            }
            //#if MC>=12101
            //$$ cars.add(new VehicleCar(definition.type(), definition.length(), definition.width(), 0, definition.bogie1(), definition.bogie2(), definition.padding1(), definition.padding2()));
            //#else
            cars.add(new VehicleCar(definition.type(), definition.length(), definition.width(), definition.bogie1(), definition.bogie2(), definition.padding1(), definition.padding2()));
            //#endif
        }
        return cars;
    }

    private static String signature(FreeConsistClient.View view) {
        final StringBuilder builder = new StringBuilder();
        for (int i = 0; i < view.cars(); i++) {
            final long[] source = FreeConsistClient.source(view.id(), i);
            builder.append(FreeConsistClient.carIdentity(view.id(), i)).append(':');
            if (source != null) {
                builder.append(source[0]).append(':').append(source[1]);
            }
            builder.append(';');
        }
        return builder.toString();
    }

    private static VehicleExtension create(MinecraftClientData data, List<VehicleCar> cars) {
        double total = 0;
        for (final VehicleCar car : cars) {
            total += car.getLength();
        }
        final Position origin = new Position(0, 0, 0);
        final PathData path = new PathData(null, 0, 0, 0, 0, total, origin, Angle.E, origin, Angle.E);
        final VehicleExtraData extraData = VehicleExtraData.create(0, 0, total, new ObjectArrayList<>(cars), new ObjectArrayList<>(), new ObjectArrayList<>(), new ObjectArrayList<>(),
            path, false, 1e-6, 1e-6, false, 1, 0);
        final Vehicle vehicle = new Vehicle(extraData, null, TransportMode.TRAIN, data);
        return new VehicleExtension(new VehicleUpdate(vehicle, extraData), data);
    }

    private static Object positions(FreeConsistClient.View view, List<VehicleCar> cars) {
        final ObjectArrayList<Object> list = new ObjectArrayList<>();
        for (int i = 0; i < cars.size(); i++) {
            final double[] points = FreeConsistClient.bogiePoints(view.id(), i);
            if (points == null || points.length < 6) {
                return null;
            }
            final ObjectArrayList<Object> bogies = new ObjectArrayList<>();
            for (int b = 0; b + 5 < points.length; b += 6) {
                final Vector ahead = new Vector(points[b], points[b + 1], points[b + 2]);
                final Vector behind = new Vector(points[b + 3], points[b + 4], points[b + 5]);
                //#if MC>=12101
                //$$ bogies.add(new Vehicle.BogiePosition(new Vehicle.PositionAndTiltAngle(ahead, 0), new Vehicle.PositionAndTiltAngle(behind, 0)));
                //#else
                bogies.add(new ObjectObjectImmutablePair<>(ahead, behind));
                //#endif
            }
            list.add(new ObjectObjectImmutablePair<>(cars.get(i), bogies));
        }
        return list;
    }

    private static boolean anyDoorOpen(FreeConsistClient.View view) {
        for (int i = 0; i < view.cars(); i++) {
            final Map<String, Double> parts = FreeConsistClient.parts(view.id(), i);
            if (cn.jstxjf_.rte.consist.PartRules.value(parts, cn.jstxjf_.rte.consist.PartRules.DOOR_LEFT) >= 0.5
                    || cn.jstxjf_.rte.consist.PartRules.value(parts, cn.jstxjf_.rte.consist.PartRules.DOOR_RIGHT) >= 0.5) {
                return true;
            }
        }
        return false;
    }

    private static void setDoorValue(VehicleExtension vehicle, double previous, double value) {
        if (doorFieldsMissing) {
            return;
        }
        try {
            final Object data = vehicle.persistentVehicleData;
            if (doorValueField == null) {
                doorValueField = data.getClass().getDeclaredField("doorValue");
                doorValueField.setAccessible(true);
                oldDoorValueField = data.getClass().getDeclaredField("oldDoorValue");
                oldDoorValueField.setAccessible(true);
                doorCooldownField = data.getClass().getDeclaredField("doorCooldown");
                doorCooldownField.setAccessible(true);
            }
            oldDoorValueField.setDouble(data, previous);
            doorValueField.setDouble(data, value);
            doorCooldownField.setInt(data, cn.jstxjf_.rte.consist.DoorMotion.cooldown(Math.max(previous, value)));
        } catch (ReflectiveOperationException | RuntimeException e) {
            doorFieldsMissing = true;
        }
    }

    private static void setOldSpeed(VehicleExtension vehicle, double value) {
        if (oldSpeedMissing) {
            return;
        }
        try {
            if (oldSpeedField == null) {
                oldSpeedField = VehicleExtension.class.getDeclaredField("oldSpeed");
                oldSpeedField.setAccessible(true);
            }
            oldSpeedField.setDouble(vehicle, value);
        } catch (ReflectiveOperationException | RuntimeException e) {
            oldSpeedMissing = true;
        }
    }

    private static final class Fake {

        private final VehicleExtension vehicle;
        private final String signature;
        private final List<VehicleCar> cars;
        private final double[] leftDoor;
        private final double[] prevLeftDoor;
        private final double[] rightDoor;
        private final double[] prevRightDoor;
        private double lastSpeed;
        private double prevDoorValue;
        private double doorValue;
        private long doorMillis;
        private double changePerTick;
        private long changedAt;

        private Fake(VehicleExtension vehicle, String signature, List<VehicleCar> cars) {
            this.vehicle = vehicle;
            this.signature = signature;
            this.cars = cars;
            this.leftDoor = new double[cars.size()];
            this.prevLeftDoor = new double[cars.size()];
            this.rightDoor = new double[cars.size()];
            this.prevRightDoor = new double[cars.size()];
        }

        private void updateSpeed(double speed) {
            final long now = System.currentTimeMillis();
            if (speed != lastSpeed) {
                changePerTick = (speed - lastSpeed) / SYNC_TICKS;
                lastSpeed = speed;
                changedAt = now;
            } else if (now - changedAt > SPEED_HOLD_MILLIS) {
                changePerTick = 0;
            }
            ((VehicleAccessor) (Object) vehicle).rte$setSpeed(speed);
            setOldSpeed(vehicle, speed - changePerTick);
        }

        private void updateDoors(FreeConsistClient.View view) {
            final long now = System.currentTimeMillis();
            final long dt = doorMillis == 0 ? 0 : now - doorMillis;
            doorMillis = now;
            final boolean stopped = Math.abs(view.speed()) < 0.05;
            double maxCurr = 0;
            double maxPrev = 0;
            final int count = Math.min(cars.size(), view.cars());
            for (int i = 0; i < count; i++) {
                final Map<String, Double> parts = FreeConsistClient.parts(view.id(), i);
                final boolean reversed = FreeConsistClient.carReversed(view.id(), i);
                final boolean wantLeft = stopped && cn.jstxjf_.rte.consist.PartRules.value(parts, reversed
                    ? cn.jstxjf_.rte.consist.PartRules.DOOR_RIGHT : cn.jstxjf_.rte.consist.PartRules.DOOR_LEFT) >= 0.5;
                final boolean wantRight = stopped && cn.jstxjf_.rte.consist.PartRules.value(parts, reversed
                    ? cn.jstxjf_.rte.consist.PartRules.DOOR_LEFT : cn.jstxjf_.rte.consist.PartRules.DOOR_RIGHT) >= 0.5;
                prevLeftDoor[i] = leftDoor[i];
                prevRightDoor[i] = rightDoor[i];
                leftDoor[i] = cn.jstxjf_.rte.consist.DoorMotion.step(leftDoor[i], wantLeft, dt);
                rightDoor[i] = cn.jstxjf_.rte.consist.DoorMotion.step(rightDoor[i], wantRight, dt);
                maxPrev = Math.max(maxPrev, Math.max(prevLeftDoor[i], prevRightDoor[i]));
                maxCurr = Math.max(maxCurr, Math.max(leftDoor[i], rightDoor[i]));
            }
            prevDoorValue = maxPrev;
            doorValue = maxCurr;
            setDoorValue(vehicle, prevDoorValue, doorValue);
        }
    }
}
