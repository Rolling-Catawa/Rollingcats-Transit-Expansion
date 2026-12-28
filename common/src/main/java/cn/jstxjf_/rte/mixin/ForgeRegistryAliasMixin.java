package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.data.LegacyRegistryAliases;
import com.google.common.collect.BiMap;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "net.minecraftforge.registries.ForgeRegistry", remap = false)
public abstract class ForgeRegistryAliasMixin {

    @Shadow(remap = false)
    @Final
    private BiMap<ResourceLocation, Object> names;

    @ModifyVariable(method = {
            "getValue(Lnet/minecraft/resources/ResourceLocation;)Ljava/lang/Object;",
            "getRaw(Lnet/minecraft/resources/ResourceLocation;)Ljava/lang/Object;",
            "containsKey(Lnet/minecraft/resources/ResourceLocation;)Z",
            "getHolder(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;",
            "getDelegate(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;"
    }, at = @At("HEAD"), argsOnly = true, remap = false)
    private ResourceLocation rte$aliasLegacyId(ResourceLocation id) {
        return LegacyRegistryAliases.resolve(id, names::containsKey);
    }
}
