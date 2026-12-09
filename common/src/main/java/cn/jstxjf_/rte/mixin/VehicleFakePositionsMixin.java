package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.consist.FakeVehiclePositions;
import org.mtr.core.data.Vehicle;
import org.mtr.core.data.VehicleCar;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectObjectImmutablePair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Vehicle.class, remap = false)
public abstract class VehicleFakePositionsMixin {

    @SuppressWarnings("unchecked")
    @Inject(method = "getVehicleCarsAndPositions", at = @At("HEAD"), cancellable = true, require = 0)
    //#if MC>=12101
    //$$ private void rte$fakePositions(CallbackInfoReturnable<ObjectArrayList<ObjectObjectImmutablePair<VehicleCar, ObjectArrayList<Vehicle.BogiePosition>>>> cir) {
        //$$ final Object positions = FakeVehiclePositions.get(((Vehicle) (Object) this).getId());
        //$$ if (positions instanceof ObjectArrayList<?>) {
            //$$ cir.setReturnValue((ObjectArrayList<ObjectObjectImmutablePair<VehicleCar, ObjectArrayList<Vehicle.BogiePosition>>>) positions);
        //$$ }
    //$$ }
    //#else
    private void rte$fakePositions(CallbackInfoReturnable<ObjectArrayList<ObjectObjectImmutablePair<VehicleCar, ObjectArrayList<ObjectObjectImmutablePair<org.mtr.core.tool.Vector, org.mtr.core.tool.Vector>>>>> cir) {
        final Object positions = FakeVehiclePositions.get(((Vehicle) (Object) this).getId());
        if (positions instanceof ObjectArrayList<?>) {
            cir.setReturnValue((ObjectArrayList<ObjectObjectImmutablePair<VehicleCar, ObjectArrayList<ObjectObjectImmutablePair<org.mtr.core.tool.Vector, org.mtr.core.tool.Vector>>>>) positions);
        }
    }
    //#endif
}
