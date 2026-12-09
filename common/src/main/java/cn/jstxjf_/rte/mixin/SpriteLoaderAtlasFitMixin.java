//#if MC>=11903
package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.render.AtlasFitter;
import net.minecraft.ReportedException;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.StitcherException;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.Executor;

@Mixin(SpriteLoader.class)
public abstract class SpriteLoaderAtlasFitMixin {

    @Unique
    private static final ThreadLocal<Boolean> RTE_FITTING = ThreadLocal.withInitial(() -> false);

    @Shadow
    @Final
    private ResourceLocation location;

    @Shadow
    @Final
    private int maxSupportedTextureSize;

    @Inject(method = "stitch", at = @At("HEAD"), cancellable = true)
    private void rte$fitIntoAtlas(List<SpriteContents> sprites, int mipLevel, Executor executor,
                                  CallbackInfoReturnable<SpriteLoader.Preparations> cir) {
        if (RTE_FITTING.get()) {
            return;
        }
        final int maxSide = AtlasFitter.maxSide(maxSupportedTextureSize);
        RTE_FITTING.set(true);
        try {
            int limit = AtlasFitter.shrinkToFit(location, sprites, mipLevel, maxSide);
            while (true) {
                try {
                    cir.setReturnValue(((SpriteLoader) (Object) this).stitch(sprites, mipLevel, executor));
                    return;
                } catch (ReportedException e) {
                    if (!(e.getCause() instanceof StitcherException)) {
                        throw e;
                    }
                    limit = AtlasFitter.shrinkAfterFailure(location, sprites, limit, mipLevel, maxSide);
                    if (limit <= 0) {
                        throw e;
                    }
                }
            }
        } finally {
            RTE_FITTING.set(false);
        }
    }
}
//#endif
