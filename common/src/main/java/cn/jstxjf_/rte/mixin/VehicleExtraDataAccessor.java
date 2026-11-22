package cn.jstxjf_.rte.mixin;

import org.mtr.core.data.VehicleExtraData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = VehicleExtraData.class, remap = false)
public interface VehicleExtraDataAccessor {

    @Invoker("getManualToAutomaticTime")
    long invokeGetManualToAutomaticTime();

    @Invoker("getTotalDistance")
    double rte$getTotalDistance();

    @Invoker("setStoppingPoint")
    void rte$setStoppingPoint(double value);

    @Invoker("setPowerLevel")
    void rte$setPowerLevel(int value);

    @Invoker("setSpeedTarget")
    void rte$setSpeedTarget(double value);

    @Invoker("openDoors")
    void rte$openDoors();

    @Invoker("setRoutePlatformInfo")
    void rte$setRoutePlatformInfo(org.mtr.core.data.Depot depot, int currentIndex);
}
