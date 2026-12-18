package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.util.RailSampling;
import org.mtr.core.data.RailMath;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = RailMath.class, remap = false)
public abstract class RailMathMixin {

    @Shadow(remap = false)
    public abstract double getLength();

    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private double rte$boundSteps(double interval) {
        return RailSampling.boundedInterval(interval, getLength());
    }
}
