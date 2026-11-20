package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.util.LegacyDoorMetadata;
import org.mtr.core.serializer.ReaderBase;
import org.mtr.resource.ModelPropertiesPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;

@Mixin(value = ModelPropertiesPart.class, remap = false)
public abstract class ModelPropertiesPartLegacyMixin implements LegacyDoorMetadata {

    @Shadow
    private boolean isDoor() {
        throw new AssertionError();
    }

    @Unique private String rte$legacyRenderCondition = "";
    @Unique private boolean rte$sideSpecific;

    @Inject(method = "<init>(Lorg/mtr/core/serializer/ReaderBase;)V", at = @At("RETURN"), require = 0)
    private void rte$readLegacyMetadata(ReaderBase reader, CallbackInfo ci) {
        rte$legacyRenderCondition = reader.getString("rteLegacyRenderCondition", "").toUpperCase(Locale.ROOT);
        rte$sideSpecific = rte$legacyRenderCondition.contains("LEFT") || rte$legacyRenderCondition.contains("RIGHT");
    }

    @Redirect(method = "writeCache", at = @At(value = "INVOKE", target = "Lorg/mtr/resource/ModelPropertiesPart;isDoor()Z"), require = 0)
    private boolean rte$renderSideConditionPerFrame(ModelPropertiesPart part) {
        return rte$sideSpecific || isDoor();
    }

    @Override
    public String rte$getLegacyDoorSide() {
        return "";
    }

    @Override
    public String rte$getLegacyRenderCondition() {
        return rte$legacyRenderCondition;
    }
}
