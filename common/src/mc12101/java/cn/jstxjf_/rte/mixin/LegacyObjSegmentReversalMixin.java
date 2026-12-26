package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.util.LegacyModelSegments;
import cn.jstxjf_.rte.util.LegacyObjPositions;
import org.mtr.legacy.resource.LegacyVehicleResource;
import org.mtr.libraries.com.google.gson.JsonArray;
import org.mtr.libraries.com.google.gson.JsonElement;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.mtr.resource.ResourceProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LegacyVehicleResource.class, remap = false)
public class LegacyObjSegmentReversalMixin {

    @Unique
    private static final String MODEL_LAMBDA_DESCRIPTOR = "(Lorg/mtr/libraries/com/google/gson/JsonObject;Lorg/mtr/libraries/com/google/gson/JsonObject;Lorg/mtr/resource/ResourceProvider;Lorg/mtr/libraries/com/google/gson/JsonObject;)Lorg/mtr/resource/VehicleModel;";
    @Unique
    private static final String MODEL_LAMBDA_1 = "lambda$convert$1" + MODEL_LAMBDA_DESCRIPTOR;
    @Unique
    private static final String MODEL_LAMBDA_2 = "lambda$convert$2" + MODEL_LAMBDA_DESCRIPTOR;

    @Inject(method = "processPositions", at = @At("HEAD"), cancellable = true, require = 0)
    private static void rte$objPositionsInModelSpace(JsonObject propertiesPartsObject, String property, boolean reversed,
                                                    JsonArray positionDefinitionPositionsArray, CallbackInfo ci) {
        if (!LegacyModelSegments.isObjCar() || !"positions".equals(property)) {
            return;
        }
        final boolean mirror = propertiesPartsObject.has("mirror") && propertiesPartsObject.get("mirror").getAsBoolean();
        if (LegacyObjPositions.ofSingleFlip(0, 0, mirror, reversed) == null) {
            return;
        }
        ci.cancel();
        try {
            for (final JsonElement element : propertiesPartsObject.getAsJsonArray(property)) {
                final JsonArray source = element.getAsJsonArray();
                final double[] position = LegacyObjPositions.ofSingleFlip(source.get(0).getAsDouble(), source.get(1).getAsDouble(), mirror, reversed);
                final JsonObject positionObject = new JsonObject();
                positionObject.addProperty("x", position[0]);
                positionObject.addProperty("z", position[1]);
                positionDefinitionPositionsArray.add(positionObject);
            }
        } catch (Exception ignored) {
        }
    }

    @ModifyVariable(method = {MODEL_LAMBDA_1, MODEL_LAMBDA_2}, at = @At("HEAD"), ordinal = 0, argsOnly = true, require = 0)
    private static JsonObject rte$scopePartsToModel(JsonObject modelPropertiesObject, JsonObject sameModelPropertiesObject, JsonObject positionDefinitionsObject,
                                                    ResourceProvider resourceProvider, JsonObject modelObject) {
        return LegacyModelSegments.filterPartsForModel(modelPropertiesObject, modelObject);
    }

    @ModifyVariable(method = {MODEL_LAMBDA_1, MODEL_LAMBDA_2}, at = @At("HEAD"), ordinal = 1, argsOnly = true, require = 0)
    private static JsonObject rte$applySegmentReversal(JsonObject positionDefinitionsObject) {
        return LegacyModelSegments.nextPositionDefinitions(positionDefinitionsObject);
    }
}
