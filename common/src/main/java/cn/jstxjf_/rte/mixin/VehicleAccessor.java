package cn.jstxjf_.rte.mixin;

import org.mtr.core.generated.data.VehicleSchema;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = VehicleSchema.class, remap = false)
public interface VehicleAccessor {
    @Accessor(value = "reversed", remap = false)
    boolean getIsReversed();

    @Accessor(value = "railProgress", remap = false)
    double getRailProgress();

    @Accessor(value = "railProgress", remap = false)
    void rte$setRailProgress(double value);

    @Accessor(value = "speed", remap = false)
    double getSpeed();

    @Accessor(value = "departureIndex", remap = false)
    long rte$getDepartureIndex();

    @Accessor(value = "sidingDepartureTime", remap = false)
    long rte$getSidingDepartureTime();

    @Accessor(value = "elapsedDwellTime", remap = false)
    long rte$getElapsedDwellTime();

    @Accessor(value = "elapsedDwellTime", remap = false)
    void rte$setElapsedDwellTime(long value);

    @Accessor(value = "speed", remap = false)
    void rte$setSpeed(double value);

    @Accessor(value = "nextStoppingIndexAto", remap = false)
    long rte$getNextStoppingIndexAto();

    @Accessor(value = "nextStoppingIndexAto", remap = false)
    void rte$setNextStoppingIndexAto(long value);

    @Accessor(value = "nextStoppingIndexManual", remap = false)
    long rte$getNextStoppingIndexManual();

    @Accessor(value = "nextStoppingIndexManual", remap = false)
    void rte$setNextStoppingIndexManual(long value);
}
