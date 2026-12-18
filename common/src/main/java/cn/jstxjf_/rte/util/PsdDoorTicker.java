package cn.jstxjf_.rte.util;

import cn.jstxjf_.rte.compat.VehicleCompat;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.mtr.core.tool.Vector;
import org.mtr.mod.block.BlockPSDAPGDoorBase;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.data.VehicleExtension;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

public final class PsdDoorTicker {

    private static final Map<BlockPSDAPGDoorBase.BlockEntityBase, Boolean> DOORS = new WeakHashMap<>();
    private static final long WRITE_GRACE_NANOS = 1_000_000_000L;
    private static final long TICK_GRACE_NANOS = 45_000_000L;
    private static final float TICK_DELTA = 2.5F;
    private static final double VEHICLE_RADIUS = 64.0;
    private static final int MAX_TRACKED = 4096;

    private PsdDoorTicker() {
    }

    public static void track(BlockPSDAPGDoorBase.BlockEntityBase door) {
        if (DOORS.size() > MAX_TRACKED) {
            DOORS.clear();
        }
        DOORS.put(door, Boolean.TRUE);
    }

    public static void clientTick() {
        if (DOORS.isEmpty()) {
            return;
        }
        final long now = System.nanoTime();
        final Iterator<BlockPSDAPGDoorBase.BlockEntityBase> iterator = DOORS.keySet().iterator();
        while (iterator.hasNext()) {
            final BlockPSDAPGDoorBase.BlockEntityBase door = iterator.next();
            if (door == null || door.getDoorValue() <= 0) {
                iterator.remove();
                continue;
            }
            final PsdDoorState state = (PsdDoorState) (Object) door;
            final long lastWrite = state.rte$lastWriteNanos();
            final long lastTick = state.rte$lastTickNanos();
            if (lastWrite != Long.MIN_VALUE && now - lastWrite < WRITE_GRACE_NANOS) {
                continue;
            }
            if (lastTick != Long.MIN_VALUE && now - lastTick < TICK_GRACE_NANOS) {
                continue;
            }
            if (rte$vehicleNearby((BlockEntity) (Object) door)) {
                continue;
            }
            door.tick(TICK_DELTA);
            state.rte$markTicked();
        }
    }

    private static boolean rte$vehicleNearby(BlockEntity door) {
        final MinecraftClientData data = MinecraftClientData.getInstance();
        if (data == null) {
            return true;
        }
        final double x = door.getBlockPos().getX();
        final double z = door.getBlockPos().getZ();
        for (final VehicleExtension vehicle : data.vehicles) {
            final Vector head = VehicleCompat.headPosition(vehicle);
            if (head != null) {
                final double reach = VEHICLE_RADIUS + vehicle.vehicleExtraData.getTotalVehicleLength();
                final double dx = head.x() - x;
                final double dz = head.z() - z;
                if (dx * dx + dz * dz < reach * reach) {
                    return true;
                }
            }
        }
        return false;
    }
}
