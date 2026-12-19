package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.ClientConfig;
import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.util.LegacyTextureNames;
import org.mtr.resource.VehicleModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Function;

@Mixin(value = VehicleModel.class, remap = false)
public class LegacyDefaultTextureMixin {

    @Unique
    private static boolean rte$reported = false;

    @ModifyArg(
        method = "getModelLoaderBase",
        at = @At(value = "INVOKE", target = "Lorg/mtr/model/ObjModelLoader;loadModel(Ljava/lang/String;Ljava/util/function/Function;Ljava/util/function/Function;ZZ)V"),
        index = 2,
        require = 0
    )
    private static Function<String, Object> rte$resolveNestedDefaultTexture(Function<String, Object> textureResolver) {
        return textureName -> {
            if (!ClientConfig.legacyDefaultTextureFallback || !LegacyTextureNames.isNestedDefault(textureName)) {
                return textureResolver.apply(textureName);
            }
            if (!rte$reported) {
                rte$reported = true;
                RTE.LOGGER.info("[LegacyTexture] material texture '{}' treated as the vehicle base texture", textureName.trim());
            }
            return textureResolver.apply(LegacyTextureNames.DEFAULT_TEXTURE);
        };
    }
}
