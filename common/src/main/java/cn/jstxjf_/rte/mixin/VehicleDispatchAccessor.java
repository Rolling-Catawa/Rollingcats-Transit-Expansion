package cn.jstxjf_.rte.mixin;

import org.mtr.core.data.Siding;
import org.mtr.core.data.Vehicle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = Vehicle.class, remap = false)
public interface VehicleDispatchAccessor {

    @Accessor(value = "siding", remap = false)
    Siding rte$getSiding();

    @Invoker(value = "setNextStoppingIndex", remap = false)
    void rte$setNextStoppingIndex();
}
