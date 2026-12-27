package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.data.GangwayMovementFrame;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectBooleanImmutablePair;
import org.mtr.mod.client.GangwayMovementPositions;
import org.mtr.mod.client.VehicleRidingMovement;
import org.mtr.mod.render.PositionAndRotation;
import org.mtr.mod.render.RenderVehicles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderVehicles.class, remap = false)
public class GangwayMovementMixin {
    @Unique
    private static final GangwayMovementFrame rte$gangwayFrame = new GangwayMovementFrame();

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private static void rte$beginMovementFrame(CallbackInfo ci) {
        rte$gangwayFrame.reset();
    }

    @Redirect(method = {"lambda$render$14", "lambda$render$4", "lambda$render$11"},
        at = @At(value = "INVOKE", target = "Lorg/mtr/mod/client/VehicleRidingMovement;movePlayer(JJILorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectArrayList;Lorg/mtr/mod/client/GangwayMovementPositions;Lorg/mtr/mod/client/GangwayMovementPositions;Lorg/mtr/mod/client/GangwayMovementPositions;Lorg/mtr/mod/render/PositionAndRotation;)V"),
        require = 0)
    private static void rte$moveAcrossGangway(long elapsed, long vehicle, int car,
            //#if MC>=12101
            //$$ ObjectArrayList<ObjectBooleanImmutablePair<net.minecraft.world.phys.AABB>> floors,
            //#else
            ObjectArrayList<ObjectBooleanImmutablePair<org.mtr.mapping.holder.Box>> floors,
            //#endif
            GangwayMovementPositions previous, GangwayMovementPositions front, GangwayMovementPositions rear,
            PositionAndRotation pose) {
        if (vehicle == 0 || vehicle != VehicleRidingMovementAccessor.rte$getRidingVehicleId()) {
            VehicleRidingMovement.movePlayer(elapsed, vehicle, car, floors, previous, front, rear, pose);
            return;
        }
        rte$gangwayFrame.move(elapsed, vehicle, car, previous != null && front != null,
            VehicleRidingMovementAccessor::rte$getRidingVehicleId,
            VehicleRidingMovementAccessor::rte$getRidingVehicleCarNumber,
            VehicleRidingMovementAccessor::rte$isOnGangway,
            time -> VehicleRidingMovement.movePlayer(time, vehicle, car, floors, previous, front, rear, pose));
    }
}
