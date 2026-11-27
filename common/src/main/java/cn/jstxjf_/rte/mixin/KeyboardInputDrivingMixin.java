package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.render.FreeConsistDriving;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputDrivingMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void rte$suppressWhileDriving(CallbackInfo ci) {
        if (FreeConsistDriving.drivingId() == 0) {
            return;
        }
        final Input input = (Input) (Object) this;
        input.forwardImpulse = 0;
        input.leftImpulse = 0;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
    }
}
