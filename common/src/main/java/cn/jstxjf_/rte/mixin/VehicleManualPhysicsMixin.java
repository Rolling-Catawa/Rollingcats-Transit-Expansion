package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.data.ManualDrivingPhysics;
import cn.jstxjf_.rte.data.TrainPhysicsStore;
import org.mtr.core.data.Vehicle;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Vehicle.class, remap = false)
public abstract class VehicleManualPhysicsMixin {

    @Unique
    private long rte$physicsMillis;

    @Unique
    private double rte$physicsSpeed;

    @Unique
    private double rte$physicsProgress;

    @Inject(method = "simulateMoving", at = @At("HEAD"), require = 0)
    private void rte$captureMotion(long millisElapsed, ObjectArrayList<?> vehiclePositions, int currentIndex, CallbackInfo ci) {
        final VehicleAccessor accessor = (VehicleAccessor) (Object) this;
        rte$physicsMillis = millisElapsed;
        rte$physicsSpeed = accessor.getSpeed();
        rte$physicsProgress = accessor.getRailProgress();
    }

    @Redirect(method = "simulateMoving", at = @At(value = "FIELD", target = "Lorg/mtr/core/data/Vehicle;railProgress:D", opcode = Opcodes.PUTFIELD, ordinal = 0), require = 0)
    private void rte$physicalAdvance(Vehicle self, double value) {
        final VehicleAccessor accessor = (VehicleAccessor) (Object) self;
        double progress = value;
        if (TrainPhysicsStore.enabled() && rte$physicsMillis > 0 && self.vehicleExtraData.getIsCurrentlyManual() && self.vehicleExtraData.getSpeedTarget() >= 0) {
            final double speed = ManualDrivingPhysics.nextSpeed(self.vehicleExtraData, ((VehicleDataAccessor) (Object) self).rte$getData(),
                rte$physicsSpeed, rte$physicsProgress, rte$physicsMillis, cn.jstxjf_.rte.data.ReverserStore.get(self.getId()));
            accessor.rte$setSpeed(speed);
            progress = rte$physicsProgress + speed * rte$physicsMillis;
        }
        accessor.rte$setRailProgress(progress);
    }
}
