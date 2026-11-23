package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.render.AtpDisplay;
import org.mtr.mod.data.VehicleExtension;
import org.mtr.mod.render.DrivingGuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DrivingGuiRenderer.class, remap = false)
public abstract class DrivingAtpDisplayMixin {

    @Shadow
    private static VehicleExtension vehicle;

    //#if MC>=12101
    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private static void rte$drawAtp(net.minecraft.client.gui.GuiGraphics graphics, CallbackInfo ci) {
        org.mtr.mapping.mapper.GraphicsHolder.createInstanceSafe(graphics, holder -> AtpDisplay.draw(holder, vehicle));
    }
    //#else
    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private static void rte$drawAtp(org.mtr.mapping.mapper.GraphicsHolder holder, CallbackInfo ci) {
        AtpDisplay.draw(holder, vehicle);
    }
    //#endif
}
