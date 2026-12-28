package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.util.PsdDoorTicker;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftPsdDoorTickMixin {

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void rte$tickPsdDoors(CallbackInfo ci) {
        PsdDoorTicker.clientTick();
    }
}
