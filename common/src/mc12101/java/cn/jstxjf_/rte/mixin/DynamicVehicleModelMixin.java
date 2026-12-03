package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.data.GangwayPolicy;
import cn.jstxjf_.rte.render.RenderUtil;
import cn.jstxjf_.rte.scripting.train.ScriptedTrainRenderers;
import cn.jstxjf_.rte.util.LegacyDoorMetadata;
import org.mtr.data.VehicleExtension;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.model.BuiltVehicleModelHolder;
import org.mtr.render.PositionAndRotation;
import org.mtr.render.StoredMatrixTransformations;
import org.mtr.resource.ModelPropertiesPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(value = BuiltVehicleModelHolder.class, remap = false)
public class DynamicVehicleModelMixin {

    @Unique
    private static final ThreadLocal<Object[]> RTE_DOOR_CONTEXT = new ThreadLocal<>();
    @Unique
    private static Field rte$doorXMultiplier;
    @Unique
    private static boolean rte$doorFieldFailed;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void rte$renderCustomTrain(
        StoredMatrixTransformations storedMatrixTransformations,
        VehicleExtension vehicle,
        int carNumber,
        boolean flag,
        int[] scrollingDisplayIndexTracker,
        int light,
        ObjectArrayList<?> openDoorways,
        boolean fromResourcePackCreator,
        CallbackInfo ci
    ) {
        RTE_DOOR_CONTEXT.remove();
        if (fromResourcePackCreator || vehicle == null) {
            return;
        }
        if (RenderUtil.shouldSkipRenderTrain(vehicle)) {
            ci.cancel();
            return;
        }
        rte$prepareLegacyDoors(vehicle, carNumber);
        final PositionAndRotation absolute = cn.jstxjf_.rte.compat.MtrRenderCapture.absoluteFor(vehicle, carNumber);
        final PositionAndRotation render = cn.jstxjf_.rte.compat.MtrRenderCapture.renderFor(vehicle, carNumber);
        final cn.jstxjf_.rte.render.train.RenderVehicleCarFrameState frameState = absolute == null ? null
            : new cn.jstxjf_.rte.render.train.RenderVehicleCarFrameState(vehicle, carNumber, null, null, null, null, absolute, render);
        ScriptedTrainRenderers.renderIfScripted(vehicle, carNumber, rte$packedLight(vehicle, carNumber, absolute), frameState);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void rte$clearLegacyDoors(StoredMatrixTransformations storedMatrixTransformations, VehicleExtension vehicle, int carNumber, boolean flag,
                                      int[] scrollingDisplayIndexTracker, int light, ObjectArrayList<?> openDoorways, boolean fromResourcePackCreator, CallbackInfo ci) {
        RTE_DOOR_CONTEXT.remove();
    }

    @Unique
    private static final String DOOR_LAMBDA_DESCRIPTOR = "(Lorg/mtr/render/StoredMatrixTransformations;Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectArrayList;Lorg/mtr/data/VehicleExtension;ZILorg/mtr/model/BuiltVehicleModelHolder$BuiltDoorModelDetails;)V";
    @Unique
    private static final String DOOR_LAMBDA_1 = "lambda$render$1" + DOOR_LAMBDA_DESCRIPTOR;
    @Unique
    private static final String DOOR_LAMBDA_2 = "lambda$render$2" + DOOR_LAMBDA_DESCRIPTOR;

    @Inject(method = {DOOR_LAMBDA_1, DOOR_LAMBDA_2}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void rte$filterSideConditionPart(StoredMatrixTransformations storedMatrixTransformations, ObjectArrayList<?> openDoorways, VehicleExtension vehicle,
                                                    boolean noOpenDoorways, int light, BuiltVehicleModelHolder.BuiltDoorModelDetails detail, CallbackInfo ci) {
        if (vehicle == null || !((Object) detail.modelPropertiesPart() instanceof LegacyDoorMetadata metadata)) {
            return;
        }
        final String condition = metadata.rte$getLegacyRenderCondition();
        final boolean left = condition.contains("LEFT");
        if (!left && !condition.contains("RIGHT")) {
            return;
        }
        final Object[] context = RTE_DOOR_CONTEXT.get();
        final boolean sideOpen = context != null && (Boolean) context[left ? 1 : 2];
        if (sideOpen != condition.endsWith("_OPEN")) {
            ci.cancel();
        }
    }

    @Redirect(
        method = {DOOR_LAMBDA_1, DOOR_LAMBDA_2},
        at = @At(value = "INVOKE", target = "Lorg/mtr/resource/ModelPropertiesPart;getDoorOffset(Lorg/mtr/render/StoredMatrixTransformations;Lorg/mtr/data/VehicleExtension;Z)Lorg/mtr/render/StoredMatrixTransformations;"),
        require = 0
    )
    private static StoredMatrixTransformations rte$openLegacyDoor(ModelPropertiesPart part, StoredMatrixTransformations storedMatrixTransformations, VehicleExtension vehicle, boolean flipped) {
        final Object[] context = RTE_DOOR_CONTEXT.get();
        if (vehicle == null && context != null) {
            final double multiplier = rte$doorXMultiplier(part);
            if (multiplier != 0) {
                final boolean left = multiplier > 0 != flipped;
                if ((Boolean) context[left ? 1 : 2]) {
                    return part.getDoorOffset(storedMatrixTransformations, (VehicleExtension) context[0], flipped);
                }
            }
        }
        return part.getDoorOffset(storedMatrixTransformations, vehicle, flipped);
    }

    @Unique
    private static void rte$prepareLegacyDoors(VehicleExtension vehicle, int carNumber) {
        if (vehicle.persistentVehicleData.getDoorValue() <= 0) {
            return;
        }
        try {
            if (!GangwayPolicy.isLegacyFormat(vehicle.vehicleExtraData.immutableVehicleCars.get(carNumber).getVehicleId())) {
                return;
            }
            final PositionAndRotation position = ScriptedTrainRenderers.getCarPositionAndRotation(vehicle, carNumber);
            if (position == null) {
                return;
            }
            final boolean[] sides = ScriptedTrainRenderers.doorSidesOf(vehicle, carNumber, position);
            if (sides[0] || sides[1]) {
                RTE_DOOR_CONTEXT.set(new Object[]{vehicle, sides[0], sides[1]});
            }
        } catch (Throwable e) {
            cn.jstxjf_.rte.RTE.LOGGER.warn("[LegacyDoor] failed to resolve door sides", e);
        }
    }

    @Unique
    private static int rte$packedLight(VehicleExtension vehicle, int carNumber, PositionAndRotation absolute) {
        final net.minecraft.client.multiplayer.ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
        final PositionAndRotation position = absolute != null ? absolute : ScriptedTrainRenderers.getCarPositionAndRotation(vehicle, carNumber);
        if (level == null || position == null) {
            return net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;
        }
        return cn.jstxjf_.rte.util.LightSampler.packed(level, position.position.x(), position.position.y() + 1, position.position.z());
    }

    @Unique
    private static double rte$doorXMultiplier(ModelPropertiesPart part) {
        if (rte$doorFieldFailed) {
            return 0;
        }
        try {
            if (rte$doorXMultiplier == null) {
                rte$doorXMultiplier = org.mtr.generated.resource.ModelPropertiesPartSchema.class.getDeclaredField("doorXMultiplier");
                rte$doorXMultiplier.setAccessible(true);
            }
            return rte$doorXMultiplier.getDouble(part);
        } catch (Throwable e) {
            rte$doorFieldFailed = true;
            return 0;
        }
    }
}
