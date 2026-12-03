package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.compat.MtrRenderCapture;
import cn.jstxjf_.rte.gfxext.model.integration.BufferSourceProxy;
import cn.jstxjf_.rte.render.RenderUtil;
import cn.jstxjf_.rte.render.train.BuiltinTrainRenderers;
import cn.jstxjf_.rte.render.train.VehicleLightRenderer;
import cn.jstxjf_.rte.scripting.ScriptContextManager;
import cn.jstxjf_.rte.scripting.train.ScriptedTrainRenderers;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.mtr.data.VehicleExtension;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectObjectImmutablePair;
import org.mtr.model.BuiltVehicleModelHolder;
import org.mtr.render.PositionAndRotation;
import org.mtr.render.RenderVehicles;
import org.mtr.render.StoredMatrixTransformations;
import org.mtr.resource.VehicleResource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderVehicles.class, remap = false)
public class RenderVehiclesMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private static void rte$renderHead(long millisElapsed, Vec3 cameraShakeOffset, CallbackInfo ci) {
        ScriptContextManager.disposeDeadContexts();
        BuiltinTrainRenderers.beginFrame();
        ScriptedTrainRenderers.beginFrame();
        VehicleLightRenderer.beginFrame();
    }

    @Unique
    private static final String CAR_LAMBDA_DESCRIPTOR = "(Lorg/mtr/render/StoredMatrixTransformations;Lorg/mtr/data/VehicleExtension;IZ[ILorg/mtr/render/PositionAndRotation;Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectArrayList;ZLorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectArrayList;Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectArrayList;Lorg/mtr/resource/VehicleResource;Lorg/mtr/render/PositionAndRotation;Lnet/minecraft/world/phys/Vec3;Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectObjectImmutablePair;DILorg/mtr/model/BuiltVehicleModelHolder;)V";
    @Unique
    private static final String CAR_LAMBDA_8 = "lambda$render$8" + CAR_LAMBDA_DESCRIPTOR;
    @Unique
    private static final String CAR_LAMBDA_11 = "lambda$render$11" + CAR_LAMBDA_DESCRIPTOR;

    @Inject(method = {CAR_LAMBDA_8, CAR_LAMBDA_11}, at = @At("HEAD"), require = 0)
    private static void rte$captureCarPose(StoredMatrixTransformations storedMatrixTransformations, VehicleExtension vehicle, int carNumber,
                                           boolean flag, int[] tracker, PositionAndRotation absolute,
                                           ObjectArrayList<?> a, boolean b, ObjectArrayList<?> c, ObjectArrayList<?> d,
                                           VehicleResource resource, PositionAndRotation render, Vec3 shake,
                                           ObjectObjectImmutablePair<?, ?> pair, double e, int f,
                                           BuiltVehicleModelHolder holder, CallbackInfo ci) {
        MtrRenderCapture.begin(storedMatrixTransformations, vehicle, carNumber, absolute, render);
    }

    @Inject(method = {CAR_LAMBDA_8, CAR_LAMBDA_11}, at = @At("RETURN"), require = 0)
    private static void rte$releaseCarPose(StoredMatrixTransformations storedMatrixTransformations, VehicleExtension vehicle, int carNumber,
                                           boolean flag, int[] tracker, PositionAndRotation absolute,
                                           ObjectArrayList<?> a, boolean b, ObjectArrayList<?> c, ObjectArrayList<?> d,
                                           VehicleResource resource, PositionAndRotation render, Vec3 shake,
                                           ObjectObjectImmutablePair<?, ?> pair, double e, int f,
                                           BuiltVehicleModelHolder holder, CallbackInfo ci) {
        MtrRenderCapture.end();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private static void rte$commitVehicleDrawsSameFrame(long millisElapsed, Vec3 cameraShakeOffset, CallbackInfo ci) {
        if (!RenderUtil.worldDrawnEarly) {
            return;
        }
        final BufferSourceProxy proxy = new BufferSourceProxy(Minecraft.getInstance().renderBuffers().bufferSource());
        cn.jstxjf_.rte.RTEClient.drawScheduler.commit(proxy, cn.jstxjf_.rte.RTEClient.drawContext);
        proxy.commit();
    }
}
