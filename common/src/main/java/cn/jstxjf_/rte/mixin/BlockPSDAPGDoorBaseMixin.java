package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.util.PsdDoorState;
import cn.jstxjf_.rte.util.PsdDoorTicker;
import org.mtr.mapping.holder.BlockEntity;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mod.block.BlockPSDAPGDoorBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BlockPSDAPGDoorBase.BlockEntityBase.class, remap = false)
public abstract class BlockPSDAPGDoorBaseMixin implements PsdDoorState {

    @Unique
    private long rte$lastWriteNanos = Long.MIN_VALUE;

    @Unique
    private long rte$lastTickNanos = Long.MIN_VALUE;

    @Inject(method = "setDoorValue", at = @At("HEAD"), remap = false, require = 0)
    private void rte$onSetDoorValue(double doorValue, CallbackInfo ci) {
        rte$markWritten();
        PsdDoorTicker.track((BlockPSDAPGDoorBase.BlockEntityBase) (Object) this);
        final BlockEntityExtension self = (BlockEntityExtension) (Object) this;
        final World world = self.getWorld2();
        if (world != null) {
            final BlockEntity below = world.getBlockEntity(self.getPos2().down(1));
            if (below != null && below.data instanceof BlockPSDAPGDoorBase.BlockEntityBase bottom) {
                ((PsdDoorState) (Object) bottom).rte$markWritten();
                PsdDoorTicker.track(bottom);
            }
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), remap = false, require = 0)
    private void rte$onTick(float tickDelta, CallbackInfo ci) {
        rte$markTicked();
    }

    @Override
    public long rte$lastWriteNanos() {
        return rte$lastWriteNanos;
    }

    @Override
    public void rte$markWritten() {
        rte$lastWriteNanos = System.nanoTime();
    }

    @Override
    public long rte$lastTickNanos() {
        return rte$lastTickNanos;
    }

    @Override
    public void rte$markTicked() {
        rte$lastTickNanos = System.nanoTime();
    }
}
