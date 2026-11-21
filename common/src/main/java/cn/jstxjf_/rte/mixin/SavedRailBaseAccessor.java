package cn.jstxjf_.rte.mixin;

import org.mtr.core.data.Position;
import org.mtr.core.generated.data.SavedRailBaseSchema;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = SavedRailBaseSchema.class, remap = false)
public interface SavedRailBaseAccessor {

    @Accessor("position1")
    Position rte$getSavedPosition1();

    @Accessor("position2")
    Position rte$getSavedPosition2();
}
