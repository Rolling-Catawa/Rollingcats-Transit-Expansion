package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.compat.SidingCompat;
import cn.jstxjf_.rte.web.DispatchService;
import org.mtr.core.data.Siding;
import org.mtr.core.data.Vehicle;
import org.mtr.libraries.it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArraySet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Siding.class, remap = false)
public abstract class SidingDispatchMixin {

    @Inject(method = {"simulateTrain", "simulateVehicles"}, at = @At("HEAD"), require = 0)
    private void rte$finishCustomTrips(long millisElapsed, ObjectArrayList<?> vehiclePositions, CallbackInfo ci) {
        if (DispatchService.STATE.customTrips().isEmpty()) {
            return;
        }
        final Siding self = (Siding) (Object) this;
        final long now = ((NameColorDataBaseSchemaAccessor) (Object) self).rte$getData().getCurrentMillis();
        SidingCompat.vehicles(self).removeIf(vehicle -> {
            final long id = vehicle.getId();
            if (!DispatchService.STATE.isCustomTrip(id)) {
                return false;
            }
            if (vehicle.getIsOnRoute()) {
                DispatchService.STATE.markCustomTripStarted(id);
                final cn.jstxjf_.rte.web.core.DispatchState.CustomTrip trip = DispatchService.STATE.customTrip(id);
                if (trip != null && trip.fromPlatform() && ((VehicleAccessor) (Object) vehicle).getRailProgress() > trip.finishDistance()) {
                    DispatchService.STATE.forget(id);
                    return true;
                }
                return false;
            }
            if (DispatchService.STATE.customTripStarted(id)) {
                DispatchService.STATE.forget(id);
                return true;
            }
            vehicle.startUp(-1, now);
            return false;
        });
    }

    @Redirect(method = {"simulateTrain", "simulateVehicles"}, at = @At(value = "INVOKE", target = "Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectArraySet;add(Ljava/lang/Object;)Z"), require = 0)
    private boolean rte$keepCustomTrips(ObjectArraySet<Object> set, Object element) {
        if (element instanceof Vehicle vehicle) {
            if (DispatchService.STATE.isCustomTrip(vehicle.getId())) {
                return false;
            }
            if (rte$isVehicleSet(set) && DispatchService.STATE.hasCustomTripOnSiding(((Siding) (Object) this).getId())) {
                return false;
            }
        }
        return set.add(element);
    }

    @Redirect(method = "simulateVehicles", at = @At(value = "INVOKE", target = "Lorg/mtr/libraries/it/unimi/dsi/fastutil/longs/Long2ObjectOpenHashMap;put(JLjava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object rte$holdSpawnDuringCustomTrip(Long2ObjectOpenHashMap<Object> map, long key, Object value) {
        if (DispatchService.STATE.hasCustomTripOnSiding(((Siding) (Object) this).getId())) {
            return null;
        }
        return map.put(key, value);
    }

    @Unique
    private boolean rte$isVehicleSet(Object set) {
        //#if MC>=12101
        //$$ return false;
        //#else
        return set == ((SidingAccessor) (Object) this).rte$getVehicles();
        //#endif
    }
}
