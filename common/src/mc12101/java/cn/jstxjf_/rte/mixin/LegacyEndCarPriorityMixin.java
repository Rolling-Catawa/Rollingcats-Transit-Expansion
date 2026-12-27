package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.util.LegacyModelSegments;
import org.mtr.legacy.resource.LegacyVehicleResource;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.resource.ResourceProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LegacyVehicleResource.class, remap = false)
public class LegacyEndCarPriorityMixin {

    @Unique
    private static final String SEGMENT_LAMBDA_DESCRIPTOR = "(Lorg/mtr/libraries/com/google/gson/JsonObject;DLorg/mtr/resource/ResourceProvider;II)Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectArrayList;";
    @Unique
    private static final String SEGMENT_LAMBDA_1 = "lambda$convert$1" + SEGMENT_LAMBDA_DESCRIPTOR;
    @Unique
    private static final String SEGMENT_LAMBDA_2 = "lambda$convert$2" + SEGMENT_LAMBDA_DESCRIPTOR;
    @Unique
    private static final String PART_LAMBDA_DESCRIPTOR = "(Ljava/lang/String;Ljava/lang/String;IILorg/mtr/libraries/com/google/gson/JsonArray;Ljava/lang/String;DZZLorg/mtr/libraries/com/google/gson/JsonArray;Lorg/mtr/libraries/com/google/gson/JsonElement;)V";
    @Unique
    private static final String PART_LAMBDA_0 = "lambda$processModel$0" + PART_LAMBDA_DESCRIPTOR;
    @Unique
    private static final String PART_LAMBDA_4 = "lambda$processModel$4" + PART_LAMBDA_DESCRIPTOR;

    @Inject(method = {SEGMENT_LAMBDA_1, SEGMENT_LAMBDA_2}, at = @At("HEAD"), require = 0)
    private void rte$beginEndCarPriority(JsonObject propertiesObject, double doorMax, ResourceProvider resourceProvider,
                                         int currentCar, int totalCars, CallbackInfoReturnable<ObjectArrayList<?>> cir) {
        LegacyModelSegments.begin(((LegacyVehicleSchemaAccessor) (Object) this).rte$getLegacyModel(), propertiesObject, currentCar, totalCars);
    }

    @Inject(method = {SEGMENT_LAMBDA_1, SEGMENT_LAMBDA_2}, at = @At("RETURN"), require = 0)
    private void rte$endEndCarPriority(JsonObject propertiesObject, double doorMax, ResourceProvider resourceProvider,
                                       int currentCar, int totalCars, CallbackInfoReturnable<ObjectArrayList<?>> cir) {
        LegacyModelSegments.end();
    }

    @Redirect(
        method = {PART_LAMBDA_0, PART_LAMBDA_4},
        at = @At(value = "INVOKE", target = "Lorg/mtr/legacy/resource/LegacyVehicleResource;matchesFilter([Ljava/lang/String;II)I", ordinal = 1),
        require = 0
    )
    private int rte$partWhitelist(String[] filters, int currentCar, int totalCars) {
        return LegacyModelSegments.whitelistStrength(filters, currentCar, totalCars);
    }

    @Redirect(
        method = {SEGMENT_LAMBDA_1, SEGMENT_LAMBDA_2},
        at = @At(value = "INVOKE", target = "Lorg/mtr/legacy/resource/LegacyVehicleResource;matchesFilter([Ljava/lang/String;II)I", ordinal = 1),
        require = 0
    )
    private int rte$segmentWhitelist(String[] filters, int currentCar, int totalCars) {
        return LegacyModelSegments.whitelistStrength(filters, currentCar, totalCars);
    }
}
