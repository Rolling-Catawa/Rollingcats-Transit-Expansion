package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.util.LegacyModelSegments;
import org.mtr.legacy.resource.LegacyVehicleResource;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.resource.ResourceProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LegacyVehicleResource.class, remap = false)
public class LegacyEndCarPriorityMixin {

    @Inject(method = "lambda$convert$1", at = @At("HEAD"), require = 0)
    private void rte$beginEndCarPriority(JsonObject propertiesObject, double doorMax, ResourceProvider resourceProvider,
                                         int currentCar, int totalCars, CallbackInfoReturnable<ObjectArrayList<?>> cir) {
        LegacyModelSegments.begin(((LegacyVehicleSchemaAccessor) (Object) this).rte$getLegacyModel(), propertiesObject, currentCar, totalCars);
    }

    @Inject(method = "lambda$convert$1", at = @At("RETURN"), require = 0)
    private void rte$endEndCarPriority(JsonObject propertiesObject, double doorMax, ResourceProvider resourceProvider,
                                       int currentCar, int totalCars, CallbackInfoReturnable<ObjectArrayList<?>> cir) {
        LegacyModelSegments.end();
    }

    @Redirect(
        method = "lambda$processModel$0",
        at = @At(value = "INVOKE", target = "Lorg/mtr/legacy/resource/LegacyVehicleResource;matchesFilter([Ljava/lang/String;II)I", ordinal = 1),
        require = 0
    )
    private int rte$partWhitelist(String[] filters, int currentCar, int totalCars) {
        return LegacyModelSegments.whitelistStrength(filters, currentCar, totalCars);
    }

    @Redirect(
        method = "lambda$convert$1",
        at = @At(value = "INVOKE", target = "Lorg/mtr/legacy/resource/LegacyVehicleResource;matchesFilter([Ljava/lang/String;II)I", ordinal = 1),
        require = 0
    )
    private int rte$segmentWhitelist(String[] filters, int currentCar, int totalCars) {
        return LegacyModelSegments.whitelistStrength(filters, currentCar, totalCars);
    }
}
