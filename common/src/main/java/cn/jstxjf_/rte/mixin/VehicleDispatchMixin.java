package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.web.DispatchService;
import cn.jstxjf_.rte.web.core.DispatchState;
import org.mtr.core.data.PathData;
import org.mtr.core.data.Siding;
import org.mtr.core.data.Vehicle;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = Vehicle.class, remap = false)
public abstract class VehicleDispatchMixin {

    @Shadow
    @Final
    private boolean isClientside;

    @Shadow
    private double deviationSpeedAdjustment;

    @Shadow
    private long deviation;

    @Inject(method = "updateDeviation", at = @At("TAIL"), require = 0)
    private void rte$customTripOnTime(CallbackInfo ci) {
        if (!isClientside && DispatchService.STATE.isCustomTrip(((Vehicle) (Object) this).getId())) {
            deviation = 0;
        }
    }

    @Inject(method = "startUp", at = @At("TAIL"), require = 0)
    private void rte$customTripNormalSpeed(long departureIndex, long sidingDepartureTime, CallbackInfo ci) {
        if (!isClientside && DispatchService.STATE.isCustomTrip(((Vehicle) (Object) this).getId())) {
            deviation = 0;
            deviationSpeedAdjustment = 1;
        }
    }

    @Unique
    private double rte$cap(double base, double limit) {
        return Double.isNaN(limit) ? base : Math.min(base, limit / Math.max(1, deviationSpeedAdjustment));
    }

    @Inject(method = "simulateStopped", at = @At("HEAD"), require = 0)
    private void rte$dispatchDwell(long millisElapsed, ObjectArrayList<?> vehiclePositions, int currentIndex, CallbackInfo ci) {
        if (isClientside || !DispatchService.hasVehicleOrders()) {
            return;
        }
        final Vehicle self = (Vehicle) (Object) this;
        final List<PathData> path = self.vehicleExtraData.immutablePath;
        if (currentIndex < 1 || currentIndex >= path.size()) {
            return;
        }
        final VehicleAccessor accessor = (VehicleAccessor) (Object) self;
        final PathData previous = path.get(currentIndex - 1);
        final long totalDwell = previous.getDwellTime();
        if (totalDwell <= 0 || accessor.getRailProgress() != path.get(currentIndex).getStartDistance()) {
            return;
        }
        final DispatchState state = DispatchService.STATE;
        final long id = self.getId();
        if (state.skipIndex(id) == currentIndex - 1) {
            accessor.rte$setElapsedDwellTime(totalDwell);
            return;
        }
        if (state.blocksDeparture(id, System.currentTimeMillis()) || state.isYielding(id)) {
            final long elapsed = accessor.rte$getElapsedDwellTime();
            final long held = cn.jstxjf_.rte.web.core.DwellHold.heldElapsed(totalDwell, elapsed, millisElapsed);
            if (held != elapsed) {
                accessor.rte$setElapsedDwellTime(held);
            }
            if (cn.jstxjf_.rte.web.core.DwellHold.forceDoors(totalDwell, millisElapsed)) {
                ((VehicleExtraDataAccessor) self.vehicleExtraData).rte$openDoors();
            }
        }
    }

    @Inject(method = "checkAndBlockSignal", at = @At("RETURN"), cancellable = true, require = 0)
    private void rte$dispatchSignal(int index, ObjectArrayList<?> vehiclePositions, boolean reserveRail, boolean secondPass, CallbackInfoReturnable<Boolean> cir) {
        if (isClientside || cir.getReturnValueZ()) {
            return;
        }
        final DispatchState state = DispatchService.STATE;
        final Vehicle self = (Vehicle) (Object) this;
        final VehicleAccessor accessor = (VehicleAccessor) (Object) self;
        if (DispatchService.hasVehicleOrders() && accessor.getSpeed() <= 0) {
            final long id = self.getId();
            if (state.isStopped(id) || (state.isHeld(id, System.currentTimeMillis()) || state.isYielding(id)) && rte$atPlatform(self.vehicleExtraData.immutablePath, accessor.getRailProgress())) {
                cir.setReturnValue(true);
                return;
            }
        }
        if (cn.jstxjf_.rte.RTEConfig.crossingInterlock && DispatchService.INTERLOCK.crossingCount() > 0) {
            final List<PathData> path = self.vehicleExtraData.immutablePath;
            if (index >= 0 && index < path.size()) {
                final PathData pathData = path.get(index);
                if (pathData.getStartDistance() >= accessor.getRailProgress() && pathData.getRail() != null
                    && DispatchService.INTERLOCK.isCrossing(pathData.getRail().getHexId())
                    && !DispatchService.INTERLOCK.tryEnter(self.getId(), pathData.getRail().getHexId(), rte$exitRails(path, index, self), System.currentTimeMillis())) {
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
        if (state.hasBlocks()) {
            final List<PathData> path = self.vehicleExtraData.immutablePath;
            if (index >= 0 && index < path.size()) {
                final PathData pathData = path.get(index);
                if (pathData.getStartDistance() >= accessor.getRailProgress() && pathData.getRail() != null && state.isBlocked(pathData.getRail().getHexId())) {
                    cir.setReturnValue(true);
                }
            }
        }
    }

    @Unique
    private static List<String> rte$exitRails(List<PathData> path, int index, Vehicle vehicle) {
        final List<String> exits = new java.util.ArrayList<>();
        double needed = vehicle.vehicleExtraData.getTotalVehicleLength() + 20;
        for (int i = index + 1; i < path.size() && needed > 0; i++) {
            final PathData pathData = path.get(i);
            if (pathData.getRail() != null) {
                exits.add(pathData.getRail().getHexId());
            }
            needed -= pathData.getEndDistance() - pathData.getStartDistance();
        }
        return exits;
    }

    @Unique
    private static boolean rte$atPlatform(List<PathData> path, double railProgress) {
        for (int i = 1; i < path.size(); i++) {
            final PathData pathData = path.get(i);
            if (pathData.getStartDistance() > railProgress + 1e-6) {
                return false;
            }
            if (Math.abs(pathData.getStartDistance() - railProgress) < 1e-6 && path.get(i - 1).getDwellTime() > 0) {
                return true;
            }
        }
        return false;
    }

    @Inject(method = "simulateMoving", at = @At("HEAD"), cancellable = true, require = 0)
    private void rte$emergencyBrake(long millisElapsed, ObjectArrayList<?> vehiclePositions, int currentIndex, CallbackInfo ci) {
        if (isClientside || !DispatchService.hasVehicleOrders()) {
            return;
        }
        final Vehicle self = (Vehicle) (Object) this;
        if (!DispatchService.STATE.isStopped(self.getId())) {
            return;
        }
        final VehicleAccessor accessor = (VehicleAccessor) (Object) self;
        final double next = accessor.getSpeed() - Siding.MAX_ACCELERATION * 2 * millisElapsed;
        if (next <= 0) {
            accessor.rte$setSpeed(0);
            final VehicleExtraDataAccessor extra = (VehicleExtraDataAccessor) self.vehicleExtraData;
            extra.rte$setSpeedTarget(0);
            extra.rte$setPowerLevel(Math.min(self.vehicleExtraData.getPowerLevel(), -1));
            ci.cancel();
        } else {
            accessor.rte$setSpeed(next);
        }
    }

    @Redirect(method = "simulateMoving", at = @At(value = "INVOKE", target = "Lorg/mtr/core/data/PathData;getSpeedLimitMetersPerMillisecond()D"), require = 0)
    private double rte$trainSpeedLimit(PathData pathData) {
        final double base = pathData.getSpeedLimitMetersPerMillisecond();
        if (isClientside) {
            return base;
        }
        double result = base;
        if (DispatchService.hasVehicleOrders()) {
            result = rte$cap(result, DispatchService.STATE.trainLimitMetersPerMillisecond(((Vehicle) (Object) this).getId()));
        }
        if (DispatchService.STATE.hasSectionLimits() && pathData.getRail() != null) {
            result = rte$cap(result, DispatchService.STATE.sectionLimitMetersPerMillisecond(pathData.getRail().getHexId()));
        }
        return result;
    }

    @Redirect(method = "simulateMoving", at = @At(value = "INVOKE", target = "Lorg/mtr/core/data/Siding;getUpcomingSlowerSpeed(Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectList;IDDD)D"), require = 0)
    private double rte$trainUpcomingSpeed(ObjectList<PathData> path, int index, double railProgress, double speed, double deceleration) {
        final double upcoming = Siding.getUpcomingSlowerSpeed(path, index, railProgress, speed, deceleration);
        if (isClientside || !DispatchService.hasVehicleOrders()) {
            return upcoming;
        }
        final double limit = DispatchService.STATE.trainLimitMetersPerMillisecond(((Vehicle) (Object) this).getId());
        if (Double.isNaN(limit)) {
            return upcoming;
        }
        final double scaled = limit / Math.max(1, deviationSpeedAdjustment);
        if (scaled >= speed) {
            return upcoming;
        }
        return upcoming >= 0 ? Math.min(upcoming, scaled) : scaled;
    }

    @Inject(method = "setNextStoppingIndex", at = @At("TAIL"), require = 0)
    private void rte$skipStop(CallbackInfo ci) {
        if (isClientside || !DispatchService.hasVehicleOrders()) {
            return;
        }
        final Vehicle self = (Vehicle) (Object) this;
        final int skip = DispatchService.STATE.skipIndex(self.getId());
        if (skip < 0) {
            return;
        }
        final VehicleAccessor accessor = (VehicleAccessor) (Object) self;
        final boolean atoMatches = accessor.rte$getNextStoppingIndexAto() == skip;
        final boolean manualMatches = accessor.rte$getNextStoppingIndexManual() == skip;
        if (!atoMatches && !manualMatches) {
            return;
        }
        final List<PathData> path = self.vehicleExtraData.immutablePath;
        int next = path.size() - 1;
        for (int i = skip + 1; i < path.size(); i++) {
            if (path.get(i).getDwellTime() > 0) {
                next = i;
                break;
            }
        }
        if (atoMatches) {
            accessor.rte$setNextStoppingIndexAto(next);
        }
        if (manualMatches) {
            accessor.rte$setNextStoppingIndexManual(next);
        }
        if (manualMatches || !self.vehicleExtraData.getIsManualAllowed()) {
            final VehicleExtraDataAccessor extra = (VehicleExtraDataAccessor) self.vehicleExtraData;
            extra.rte$setStoppingPoint(next >= path.size() - 1 ? extra.rte$getTotalDistance() : path.get(next).getEndDistance());
        }
    }

    @Redirect(method = "writeVehiclePositions", at = @At(value = "INVOKE", target = "Lorg/mtr/core/data/VehicleExtraData;setRoutePlatformInfo(Lorg/mtr/core/data/Depot;I)V"), require = 0)
    private void rte$customTripRouteInfo(org.mtr.core.data.VehicleExtraData extraData, org.mtr.core.data.Depot depot, int currentIndex) {
        final boolean custom = !isClientside && DispatchService.STATE.isCustomTrip(((Vehicle) (Object) this).getId());
        ((VehicleExtraDataAccessor) extraData).rte$setRoutePlatformInfo(custom ? null : depot, currentIndex);
    }
}
