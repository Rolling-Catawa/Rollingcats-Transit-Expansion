package cn.jstxjf_.rte.util;

import cn.jstxjf_.rte.ClientConfig;
import cn.jstxjf_.rte.mixin.VehicleRidingMovementAccessor;
import cn.jstxjf_.rte.scripting.train.ScriptedTrainRenderers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import cn.jstxjf_.rte.render.FreeConsistClient;
import cn.jstxjf_.rte.render.FreeConsistRiding;
import net.minecraft.world.phys.AABB;
import org.mtr.core.data.VehicleCar;
import org.mtr.core.tool.Vector;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.data.VehicleExtension;
import org.mtr.mod.render.PositionAndRotation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class TrainCollisionManager {

    public static final double MIN_HEIGHT = 1;
    public static final double MAX_HEIGHT = 8;
    public static final int MAX_LAYOUT_BOXES = 256;
    private static final double WALL = 0.25;
    private static final double FREE_CONSIST_OPEN_SPEED = 0.1;
    private static final double FREE_CONSIST_DEFAULT_WIDTH = 3;
    private static final double FREE_CONSIST_FLOOR = 0.5;
    private static final double ROOF = 0.25;
    private static final double STAND_TOLERANCE = 0.15;
    private static final double STAND_MARGIN = 0.3;
    private static final double MAX_CARRY_DISTANCE = 8;
    private static final int PRUNE_INTERVAL_TICKS = 100;

    private static final Map<Long, Map<Integer, CarOverride>> OVERRIDES = new ConcurrentHashMap<>();

    private static long carriedVehicleId;
    private static int carriedCar = -1;
    private static PositionAndRotation carriedPose;
    private static int ticksSincePrune;

    private TrainCollisionManager() {
    }

    public record LocalBox(double x, double y, double z, double width, double height, double length) {

        private boolean containsFootprint(double localX, double localZ, double margin) {
            return Math.abs(localX - x) <= width / 2 + margin && Math.abs(localZ - z) <= length / 2 + margin;
        }

        private double top() {
            return y + height;
        }
    }

    private static final class CarOverride {
        private volatile Double height;
        private volatile List<LocalBox> layout;
        private volatile boolean disabled;

        private boolean isEmpty() {
            return height == null && layout == null && !disabled;
        }
    }

    private record CarPose(VehicleExtension vehicle, int car, VehicleCar data, PositionAndRotation pose) {
    }

    public static List<OrientedBox> getClientBoxes(Entity entity, AABB query) {
        if (!(entity instanceof LocalPlayer)) {
            return Collections.emptyList();
        }
        try {
            final List<OrientedBox> result = new ArrayList<>();
            if (ClientConfig.trainCollision && !isRiding()) {
                for (final CarPose carPose : carsNear(query)) {
                    for (final LocalBox box : boxes(carPose)) {
                        addIfNear(result, orient(carPose.pose, box), query);
                    }
                }
            }
            addFreeConsistBoxes(result, query);
            return result;
        } catch (Throwable ignored) {
            return Collections.emptyList();
        }
    }

    private static void addIfNear(List<OrientedBox> result, OrientedBox box, AABB query) {
        final double[] bounds = box.bounds();
        if (bounds[3] >= query.minX && bounds[0] <= query.maxX && bounds[4] >= query.minY && bounds[1] <= query.maxY
            && bounds[5] >= query.minZ && bounds[2] <= query.maxZ) {
            result.add(box);
        }
    }

    private static void addFreeConsistBoxes(List<OrientedBox> result, AABB query) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.level.dimension().location().toString().equals(FreeConsistClient.dimension())) {
            return;
        }
        final double height = clamp(ClientConfig.trainCollisionHeight, MIN_HEIGHT, MAX_HEIGHT);
        final double centerX = (query.minX + query.maxX) / 2;
        final double centerZ = (query.minZ + query.maxZ) / 2;
        for (final FreeConsistClient.View view : FreeConsistClient.views()) {
            final boolean stopped = Math.abs(view.speed()) < FREE_CONSIST_OPEN_SPEED;
            for (int index = 0; index < view.cars(); index++) {
                final double[] points = FreeConsistClient.carPoints(view.id(), index);
                if (points == null) {
                    continue;
                }
                final double midX = (points[0] + points[3]) / 2;
                final double midY = (points[1] + points[4]) / 2 + FreeConsistRiding.FLOOR;
                final double midZ = (points[2] + points[5]) / 2;
                final double length = Math.sqrt(square(points[3] - points[0]) + square(points[4] - points[1]) + square(points[5] - points[2]));
                if (length < 1e-6 || square(midX - centerX) + square(midZ - centerZ) > square(length / 2 + 8)) {
                    continue;
                }
                final FreeConsistClient.Definition definition = FreeConsistClient.definition(view.id(), index);
                final double width = definition == null || !(definition.width() > 0) ? FREE_CONSIST_DEFAULT_WIDTH : definition.width();
                final OrientedBox frame = OrientedBox.along(midX, midY, midZ, points[3] - points[0], points[4] - points[1], points[5] - points[2], 0, 0, 0);
                final java.util.Map<String, Double> carParts = FreeConsistClient.parts(view.id(), index);
                final boolean leftOpen = stopped && (!view.driven() || cn.jstxjf_.rte.consist.PartRules.value(carParts, cn.jstxjf_.rte.consist.PartRules.DOOR_LEFT) >= 0.5);
                final boolean rightOpen = stopped && (!view.driven() || cn.jstxjf_.rte.consist.PartRules.value(carParts, cn.jstxjf_.rte.consist.PartRules.DOOR_RIGHT) >= 0.5);
                for (final LocalBox box : carShell(width, length, height, !leftOpen, !rightOpen, index == 0, index == view.cars() - 1)) {
                    addIfNear(result, place(frame, box), query);
                }
            }
        }
    }

    private static List<LocalBox> carShell(double width, double length, double height, boolean leftWall, boolean rightWall, boolean frontEnd, boolean rearEnd) {
        final double wallHeight = Math.max(0.05, height - ROOF);
        final List<LocalBox> boxes = new ArrayList<>(6);
        boxes.add(new LocalBox(0, -FREE_CONSIST_FLOOR, 0, width, FREE_CONSIST_FLOOR, length));
        boxes.add(new LocalBox(0, height - ROOF, 0, width, ROOF, length));
        if (rearEnd) {
            boxes.add(new LocalBox(0, 0, length / 2 - WALL / 2, width, wallHeight, WALL));
        }
        if (frontEnd) {
            boxes.add(new LocalBox(0, 0, -length / 2 + WALL / 2, width, wallHeight, WALL));
        }
        if (rightWall) {
            boxes.add(new LocalBox(width / 2 - WALL / 2, 0, 0, WALL, wallHeight, length));
        }
        if (leftWall) {
            boxes.add(new LocalBox(-width / 2 + WALL / 2, 0, 0, WALL, wallHeight, length));
        }
        return boxes;
    }

    private static OrientedBox place(OrientedBox frame, LocalBox box) {
        final double y = box.y + box.height / 2;
        return new OrientedBox(
            frame.cx() + frame.rx() * box.x + frame.ux() * y + frame.fx() * box.z,
            frame.cy() + frame.ry() * box.x + frame.uy() * y + frame.fy() * box.z,
            frame.cz() + frame.rz() * box.x + frame.uz() * y + frame.fz() * box.z,
            frame.rx(), frame.ry(), frame.rz(), frame.ux(), frame.uy(), frame.uz(), frame.fx(), frame.fy(), frame.fz(),
            box.width / 2, box.height / 2, box.length / 2);
    }

    private static double square(double value) {
        return value * value;
    }

    private static OrientedBox orient(PositionAndRotation pose, LocalBox box) {
        final Vector origin = toWorld(pose, new Vector(0, 0, 0));
        final Vector center = toWorld(pose, new Vector(box.x, box.y + box.height / 2, box.z));
        final double[] right = axis(toWorld(pose, new Vector(1, 0, 0)), origin);
        final double[] up = axis(toWorld(pose, new Vector(0, 1, 0)), origin);
        final double[] forward = axis(toWorld(pose, new Vector(0, 0, 1)), origin);
        return new OrientedBox(center.x(), center.y(), center.z(), right[0], right[1], right[2], up[0], up[1], up[2],
            forward[0], forward[1], forward[2], box.width / 2, box.height / 2, box.length / 2);
    }

    private static double[] axis(Vector tip, Vector origin) {
        final double x = tip.x() - origin.x();
        final double y = tip.y() - origin.y();
        final double z = tip.z() - origin.z();
        final double length = Math.max(1e-9, Math.sqrt(x * x + y * y + z * z));
        return new double[]{x / length, y / length, z / length};
    }

    public static void clientTick() {
        if (++ticksSincePrune >= PRUNE_INTERVAL_TICKS) {
            ticksSincePrune = 0;
            prune();
        }
        final LocalPlayer player = Minecraft.getInstance().player;
        if (!ClientConfig.trainCollision || player == null || player.isSpectator() || player.noPhysics || isRiding()) {
            clearCarry();
            return;
        }
        try {
            carryPlayer(player);
            updateStanding(player);
        } catch (Throwable ignored) {
            clearCarry();
        }
    }

    public static void setLayout(long vehicleId, int car, List<LocalBox> layout) {
        update(vehicleId, car, override -> override.layout = layout == null || layout.isEmpty() ? null : List.copyOf(layout));
    }

    public static void setHeight(long vehicleId, int car, Double height) {
        update(vehicleId, car, override -> override.height = height == null ? null : clamp(height, MIN_HEIGHT, MAX_HEIGHT));
    }

    public static void setEnabled(long vehicleId, int car, boolean enabled) {
        update(vehicleId, car, override -> override.disabled = !enabled);
    }

    public static List<LocalBox> parseLayout(String value) {
        final List<LocalBox> boxes = new ArrayList<>();
        if (value == null || value.isBlank()) {
            return boxes;
        }
        for (final String entry : value.split(";")) {
            if (boxes.size() >= MAX_LAYOUT_BOXES) {
                break;
            }
            final String[] parts = entry.trim().split(",");
            if (parts.length != 6) {
                continue;
            }
            try {
                final double[] values = new double[6];
                for (int i = 0; i < 6; i++) {
                    values[i] = Double.parseDouble(parts[i].trim());
                    if (!Double.isFinite(values[i])) {
                        throw new NumberFormatException();
                    }
                }
                boxes.add(new LocalBox(
                    clamp(values[0], -32, 32), clamp(values[1], -8, 16), clamp(values[2], -64, 64),
                    clamp(values[3], 0.05, 32), clamp(values[4], 0.05, 16), clamp(values[5], 0.05, 128)));
            } catch (NumberFormatException ignored) {
            }
        }
        return boxes;
    }

    public static String formatBox(double x, double y, double z, double width, double height, double length) {
        return String.format(Locale.ROOT, "%.4f,%.4f,%.4f,%.4f,%.4f,%.4f", x, y, z, width, height, length);
    }

    private static void update(long vehicleId, int car, java.util.function.Consumer<CarOverride> change) {
        final Map<Integer, CarOverride> cars = OVERRIDES.computeIfAbsent(vehicleId, ignored -> new ConcurrentHashMap<>());
        final CarOverride override = cars.computeIfAbsent(car, ignored -> new CarOverride());
        change.accept(override);
        if (override.isEmpty()) {
            cars.remove(car);
            if (cars.isEmpty()) {
                OVERRIDES.remove(vehicleId);
            }
        }
    }

    private static void prune() {
        if (OVERRIDES.isEmpty()) {
            return;
        }
        final Set<Long> alive = new HashSet<>();
        for (final VehicleExtension vehicle : MinecraftClientData.getInstance().vehicles) {
            alive.add(vehicle.getId());
        }
        OVERRIDES.keySet().removeIf(id -> !alive.contains(id));
    }

    private static boolean isRiding() {
        try {
            return VehicleRidingMovementAccessor.rte$getRidingVehicleId() != 0;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void carryPlayer(LocalPlayer player) {
        if (carriedPose == null) {
            return;
        }
        final CarPose now = findCar(carriedVehicleId, carriedCar);
        if (now == null) {
            clearCarry();
            return;
        }
        final Vector local = toLocal(carriedPose, player.getX(), player.getY(), player.getZ());
        final Vector world = toWorld(now.pose, local);
        final double dx = world.x() - player.getX();
        final double dy = world.y() - player.getY();
        final double dz = world.z() - player.getZ();
        if (dx * dx + dy * dy + dz * dz > MAX_CARRY_DISTANCE * MAX_CARRY_DISTANCE) {
            clearCarry();
            return;
        }
        player.setPos(world.x(), world.y(), world.z());
        final float yawChange = (float) -Math.toDegrees(wrapRadians(now.pose.yaw - carriedPose.yaw));
        player.setYRot(player.getYRot() + yawChange);
        player.setYHeadRot(player.getYHeadRot() + yawChange);
        player.yRotO += yawChange;
        player.yHeadRotO += yawChange;
    }

    private static void updateStanding(LocalPlayer player) {
        if (!cn.jstxjf_.rte.compat.McCompat.onGround(player)) {
            clearCarry();
            return;
        }
        final AABB feet = player.getBoundingBox();
        final AABB query = new AABB(feet.minX, feet.minY - 1, feet.minZ, feet.maxX, feet.minY + 0.5, feet.maxZ);
        for (final CarPose carPose : carsNear(query)) {
            final Vector local = toLocal(carPose.pose, player.getX(), player.getY(), player.getZ());
            for (final LocalBox box : boxes(carPose)) {
                if (box.containsFootprint(local.x(), local.z(), STAND_MARGIN) && Math.abs(local.y() - box.top()) <= STAND_TOLERANCE) {
                    carriedVehicleId = carPose.vehicle.getId();
                    carriedCar = carPose.car;
                    carriedPose = carPose.pose;
                    return;
                }
            }
        }
        clearCarry();
    }

    private static void clearCarry() {
        carriedVehicleId = 0;
        carriedCar = -1;
        carriedPose = null;
    }

    private static CarPose findCar(long vehicleId, int car) {
        for (final VehicleExtension vehicle : MinecraftClientData.getInstance().vehicles) {
            if (vehicle.getId() != vehicleId) {
                continue;
            }
            final List<VehicleCar> cars = carsOf(vehicle);
            if (car < 0 || car >= cars.size()) {
                return null;
            }
            final PositionAndRotation pose = ScriptedTrainRenderers.getCarPositionAndRotation(vehicle, car);
            return pose == null ? null : new CarPose(vehicle, car, cars.get(car), pose);
        }
        return null;
    }

    private static List<CarPose> carsNear(AABB query) {
        final List<CarPose> result = new ArrayList<>();
        final double centerX = (query.minX + query.maxX) / 2;
        final double centerZ = (query.minZ + query.maxZ) / 2;
        final double queryRadius = Math.hypot(query.maxX - query.minX, query.maxZ - query.minZ) / 2;
        for (final VehicleExtension vehicle : MinecraftClientData.getInstance().vehicles) {
            final Map<Integer, CarOverride> overrides = OVERRIDES.get(vehicle.getId());
            final List<VehicleCar> cars = carsOf(vehicle);
            for (int car = 0; car < cars.size(); car++) {
                final CarOverride override = overrides == null ? null : overrides.get(car);
                if (override != null && override.disabled) {
                    continue;
                }
                final VehicleCar data = cars.get(car);
                final PositionAndRotation pose = ScriptedTrainRenderers.getCarPositionAndRotation(vehicle, car);
                if (pose == null) {
                    continue;
                }
                final double reach = Math.hypot(data.getLength() / 2, data.getWidth() / 2) + queryRadius + 2;
                final double dx = pose.position.x() - centerX;
                final double dz = pose.position.z() - centerZ;
                if (dx * dx + dz * dz > reach * reach) {
                    continue;
                }
                if (query.maxY < pose.position.y() - 2 || query.minY > pose.position.y() + MAX_HEIGHT + 2) {
                    continue;
                }
                result.add(new CarPose(vehicle, car, data, pose));
            }
        }
        return result;
    }

    private static List<VehicleCar> carsOf(VehicleExtension vehicle) {
        final List<VehicleCar> cars = new ArrayList<>();
        try {
            vehicle.getVehicleCarsAndPositions().forEach(pair -> cars.add(pair.left()));
        } catch (Throwable ignored) {
        }
        return cars;
    }

    private static List<LocalBox> boxes(CarPose carPose) {
        final Map<Integer, CarOverride> overrides = OVERRIDES.get(carPose.vehicle.getId());
        final CarOverride override = overrides == null ? null : overrides.get(carPose.car);
        if (override != null && override.layout != null) {
            return override.layout;
        }
        final double height = override != null && override.height != null
            ? override.height
            : clamp(ClientConfig.trainCollisionHeight, MIN_HEIGHT, MAX_HEIGHT);
        final double width = Math.max(0.5, carPose.data.getWidth());
        final double length = Math.max(0.5, carPose.data.getLength());
        final double wallHeight = Math.max(0.05, height - ROOF);
        final List<LocalBox> boxes = new ArrayList<>(5);
        boxes.add(new LocalBox(0, height - ROOF, 0, width, ROOF, length));
        boxes.add(new LocalBox(0, 0, length / 2 - WALL / 2, width, wallHeight, WALL));
        boxes.add(new LocalBox(0, 0, -length / 2 + WALL / 2, width, wallHeight, WALL));
        if (!doorsOpen(carPose.vehicle)) {
            boxes.add(new LocalBox(width / 2 - WALL / 2, 0, 0, WALL, wallHeight, length));
            boxes.add(new LocalBox(-width / 2 + WALL / 2, 0, 0, WALL, wallHeight, length));
        }
        return boxes;
    }

    private static boolean doorsOpen(VehicleExtension vehicle) {
        try {
            return vehicle.persistentVehicleData.getDoorValue() > 0;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Vector toLocal(PositionAndRotation pose, double x, double y, double z) {
        //#if MC>=12101
        //$$ return pose.transformBackwards(new Vector(x, y, z), Vector::rotateX, Vector::rotateY, Vector::rotateZ, Vector::add);
        //#else
        return pose.transformBackwards(new Vector(x, y, z), Vector::rotateX, Vector::rotateY, Vector::add);
        //#endif
    }

    private static Vector toWorld(PositionAndRotation pose, Vector local) {
        //#if MC>=12101
        //$$ return pose.transformForwards(local, Vector::rotateX, Vector::rotateY, Vector::rotateZ, Vector::add);
        //#else
        return pose.transformForwards(local, Vector::rotateX, Vector::rotateY, Vector::add);
        //#endif
    }

    private static double wrapRadians(double value) {
        double result = value % (Math.PI * 2);
        if (result > Math.PI) {
            result -= Math.PI * 2;
        } else if (result < -Math.PI) {
            result += Math.PI * 2;
        }
        return result;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
