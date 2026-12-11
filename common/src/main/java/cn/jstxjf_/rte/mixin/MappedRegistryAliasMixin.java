package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.data.LegacyRegistryAliases;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Map;

@Mixin(MappedRegistry.class)
public abstract class MappedRegistryAliasMixin<T> {

    @Shadow
    @Final
    private Map<ResourceLocation, Holder.Reference<T>> byLocation;

    @ModifyVariable(method = {
            "get(Lnet/minecraft/resources/ResourceLocation;)Ljava/lang/Object;",
            "containsKey(Lnet/minecraft/resources/ResourceLocation;)Z"
    }, at = @At("HEAD"), argsOnly = true)
    private ResourceLocation rte$aliasLegacyId(ResourceLocation id) {
        return LegacyRegistryAliases.resolve(id, byLocation::containsKey);
    }

    //#if MC>=12100
    //$$ @ModifyVariable(method = "getHolder(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;", at = @At("HEAD"), argsOnly = true)
    //$$ private ResourceLocation rte$aliasLegacyHolderId(ResourceLocation id) {
    //$$     return LegacyRegistryAliases.resolve(id, byLocation::containsKey);
    //$$ }
    //#endif
}
