package cn.jstxjf_.rte.mixin;

import org.mtr.legacy.resource.LegacyVehicleResource;
import org.mtr.libraries.com.google.gson.JsonArray;
import org.mtr.libraries.com.google.gson.JsonElement;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;

@Mixin(value = LegacyVehicleResource.class, remap = false)
public class LegacyPlugDoorFixMixin {

    @Unique
    private static final String PART_LAMBDA_DESCRIPTOR = "(Ljava/lang/String;Ljava/lang/String;IILorg/mtr/libraries/com/google/gson/JsonArray;Ljava/lang/String;DZZLorg/mtr/libraries/com/google/gson/JsonArray;Lorg/mtr/libraries/com/google/gson/JsonElement;)V";
    @Unique
    private static final String PART_LAMBDA_0 = "lambda$processModel$0" + PART_LAMBDA_DESCRIPTOR;
    @Unique
    private static final String PART_LAMBDA_4 = "lambda$processModel$4" + PART_LAMBDA_DESCRIPTOR;

    @Unique
    private static final ThreadLocal<Object[]> RTE_PART_STATE = new ThreadLocal<>();

    @Inject(method = {PART_LAMBDA_0, PART_LAMBDA_4}, at = @At("HEAD"), require = 0)
    private void rte$normaliseDoorCondition(String whitelistedCars, String blacklistedCars, int unused3, int unused4,
                                            JsonArray outputParts, String unused6, double unused7, boolean unused8, boolean unused9,
                                            JsonArray unused10, JsonElement sourceElement, CallbackInfo ci) {
        RTE_PART_STATE.remove();
        try {
            if (sourceElement == null || !sourceElement.isJsonObject()) {
                return;
            }
            final JsonObject source = sourceElement.getAsJsonObject();
            String renderStage = "";
            boolean dropPart = false;
            if (source.has("stage") && source.get("stage").isJsonPrimitive()) {
                final String stage = source.get("stage").getAsString().toUpperCase(Locale.ROOT);
                switch (stage) {
                    case "LIGHTS" -> renderStage = "LIGHT";
                    case "ALWAYS_ON_LIGHTS" -> renderStage = "ALWAYS_ON_LIGHT";
                    case "INTERIOR", "INTERIOR_TRANSLUCENT", "EXTERIOR" -> renderStage = stage;
                    default -> dropPart = true;
                }
            }
            String condition = "";
            if (source.has("render_condition") && source.get("render_condition").isJsonPrimitive()) {
                final String raw = source.get("render_condition").getAsString();
                condition = switch (raw.toUpperCase(Locale.ROOT)) {
                    case "DOOR_OPEN" -> "DOORS_OPEN";
                    case "DOOR_LEFT_OPEN" -> "DOORS_LEFT_OPEN";
                    case "DOOR_RIGHT_OPEN" -> "DOORS_RIGHT_OPEN";
                    case "DOOR_CLOSED" -> "DOORS_CLOSED";
                    case "DOOR_LEFT_CLOSED" -> "DOORS_LEFT_CLOSED";
                    case "DOOR_RIGHT_CLOSED" -> "DOORS_RIGHT_CLOSED";
                    default -> raw.toUpperCase(Locale.ROOT);
                };
                if (!condition.equals(raw)) {
                    source.addProperty("render_condition", condition);
                }
            }
            RTE_PART_STATE.set(new Object[]{outputParts == null ? 0 : outputParts.size(), renderStage, condition, dropPart});
        } catch (Throwable e) {
            cn.jstxjf_.rte.RTE.LOGGER.warn("[LegacyDoorCondition] normalisation failed", e);
        }
    }

    @Inject(method = {PART_LAMBDA_0, PART_LAMBDA_4}, at = @At("RETURN"), require = 0)
    private void rte$retainLegacyDoorMetadata(String whitelistedCars, String blacklistedCars, int unused3, int unused4,
                                              JsonArray outputParts, String unused6, double unused7, boolean unused8, boolean unused9,
                                              JsonArray unused10, JsonElement sourceElement, CallbackInfo ci) {
        final Object[] state = RTE_PART_STATE.get();
        RTE_PART_STATE.remove();
        if (state == null || outputParts == null) {
            return;
        }
        final int start = Math.max(0, (Integer) state[0]);
        if ((Boolean) state[3]) {
            for (int i = outputParts.size() - 1; i >= start; i--) {
                outputParts.remove(i);
            }
            return;
        }
        final String renderStage = (String) state[1];
        final String condition = (String) state[2];
        final boolean sideSpecific = condition.contains("LEFT") || condition.contains("RIGHT");
        for (int i = start; i < outputParts.size(); i++) {
            if (!outputParts.get(i).isJsonObject()) {
                continue;
            }
            final JsonObject converted = outputParts.get(i).getAsJsonObject();
            if (!renderStage.isEmpty()) {
                converted.addProperty("renderStage", renderStage);
            }
            if (!condition.isEmpty()) {
                converted.addProperty("rteLegacyRenderCondition", condition);
                if (sideSpecific && condition.endsWith("_CLOSED")) {
                    converted.addProperty("condition", "NORMAL");
                }
            }
        }
    }
}
