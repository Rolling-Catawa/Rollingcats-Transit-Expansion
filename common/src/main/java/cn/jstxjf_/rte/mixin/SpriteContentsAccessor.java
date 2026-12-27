//#if MC>=11903
package cn.jstxjf_.rte.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SpriteContents.class)
public interface SpriteContentsAccessor {
    @Accessor("originalImage")
    NativeImage rte$getOriginalImage();

    @Mutable
    @Accessor("originalImage")
    void rte$setOriginalImage(NativeImage image);

    @Mutable
    @Accessor("width")
    void rte$setWidth(int width);

    @Mutable
    @Accessor("height")
    void rte$setHeight(int height);

    @Accessor("byMipLevel")
    void rte$setByMipLevel(NativeImage[] images);
}
//#endif
