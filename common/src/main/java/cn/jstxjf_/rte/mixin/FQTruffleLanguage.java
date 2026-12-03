package cn.jstxjf_.rte.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(value = com.oracle.truffle.api.TruffleLanguage.class, remap = false)
public abstract class FQTruffleLanguage {

    @Overwrite(remap = false)
    protected boolean isThreadAccessAllowed(Thread thread, boolean singleThreaded) {
        return true;
    }
}
