package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.util.LegacyModelSegments;
import org.mtr.legacy.resource.LegacyVehicleResource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = LegacyVehicleResource.class, remap = false)
public class LegacyEndCarPriorityMixin {

    @Redirect(
        method = "lambda$processModel$6",
        at = @At(value = "INVOKE", target = "Lorg/mtr/legacy/resource/LegacyVehicleResource;matchesFilter([Ljava/lang/String;II)I", ordinal = 1),
        require = 0
    )
    private int rte$partWhitelist(String[] filters, int currentCar, int totalCars) {
        return LegacyModelSegments.whitelistStrength(filters, currentCar, totalCars);
    }

    @Redirect(
        method = "lambda$convert$4",
        at = @At(value = "INVOKE", target = "Lorg/mtr/legacy/resource/LegacyVehicleResource;matchesFilter([Ljava/lang/String;II)I", ordinal = 1),
        require = 0
    )
    private int rte$segmentWhitelist(String[] filters, int currentCar, int totalCars) {
        return LegacyModelSegments.whitelistStrength(filters, currentCar, totalCars);
    }
}
