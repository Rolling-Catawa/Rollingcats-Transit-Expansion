package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.data.ManualDrivingPhysics;
import cn.jstxjf_.rte.data.ReverserStore;
import cn.jstxjf_.rte.data.TrainPhysicsStore;
import cn.jstxjf_.rte.physics.Reverser;
import org.mtr.core.data.Data;
import org.mtr.core.data.PathData;
import org.mtr.core.data.Siding;
import org.mtr.core.data.Vehicle;
import org.mtr.core.simulation.Simulator;
import org.mtr.core.tool.Vector;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = Vehicle.class, remap = false)
public abstract class VehicleReverseMixin {

    @Unique
    private static final double RTE_REAR_CLEARANCE = 30;

    @Unique
    private double rte$reverseSpeed;

    @Inject(method = "simulateStopped", at = @At("HEAD"), cancellable = true, require = 0)
    private void rte$reverse(long millisElapsed, ObjectArrayList<?> vehiclePositions, int currentIndex, CallbackInfo ci) {
        final Vehicle self = (Vehicle) (Object) this;
        if (!TrainPhysicsStore.enabled() || !self.vehicleExtraData.getIsCurrentlyManual()) {
            rte$reverseSpeed = 0;
            return;
        }
        final Reverser reverser = ReverserStore.get(self.getId());
        if (reverser == Reverser.FORWARD) {
            rte$reverseSpeed = 0;
            return;
        }
        if (reverser == Reverser.NEUTRAL) {
            rte$reverseSpeed = 0;
            if (self.vehicleExtraData.getPowerLevel() > 0) {
                ci.cancel();
            }
            return;
        }
        ci.cancel();
        final VehicleAccessor accessor = (VehicleAccessor) (Object) self;
        final List<PathData> path = self.vehicleExtraData.immutablePath;
        if (path.isEmpty() || millisElapsed <= 0) {
            return;
        }
        final Data data = ((VehicleDataAccessor) (Object) self).rte$getData();
        final double progress = accessor.getRailProgress();
        final double length = self.vehicleExtraData.getTotalVehicleLength();
        double speed = ManualDrivingPhysics.reverseSpeed(self.vehicleExtraData, data, rte$reverseSpeed, progress, millisElapsed);
        final double limit = Reverser.reverseLimit(progress, path.get(0).getStartDistance(), ReverserStore.reverseStart(self.getId(), progress), length);
        if (limit <= 0 || speed > 0 && data instanceof Simulator simulator && rte$rearBlocked(simulator, self, path, data, progress - length)) {
            speed = 0;
        }
        final double move = Math.min(limit, speed * millisElapsed / 1000);
        rte$reverseSpeed = move <= 0 ? 0 : speed;
        if (move > 0) {
            accessor.rte$setRailProgress(progress - move);
        }
    }

    @Unique
    private static boolean rte$rearBlocked(Simulator simulator, Vehicle self, List<PathData> path, Data data, double tailProgress) {
        final Vector tail = ManualDrivingPhysics.positionAt(path, data, tailProgress);
        if (tail == null) {
            return false;
        }
        for (final Siding siding : new ArrayList<>(simulator.sidings)) {
            for (final Vehicle other : new ArrayList<>(cn.jstxjf_.rte.compat.SidingCompat.vehicles(siding))) {
                if (other == self || !other.getIsOnRoute() || other.vehicleExtraData.immutablePath.isEmpty()) {
                    continue;
                }
                final VehicleAccessor accessor = (VehicleAccessor) (Object) other;
                final List<PathData> otherPath = other.vehicleExtraData.immutablePath;
                final Vector head = ManualDrivingPhysics.positionAt(otherPath, data, accessor.getRailProgress());
                final Vector otherTail = ManualDrivingPhysics.positionAt(otherPath, data, accessor.getRailProgress() - other.vehicleExtraData.getTotalVehicleLength());
                if (head != null && head.distanceTo(tail) < RTE_REAR_CLEARANCE || otherTail != null && otherTail.distanceTo(tail) < RTE_REAR_CLEARANCE) {
                    return true;
                }
            }
        }
        return false;
    }
}
