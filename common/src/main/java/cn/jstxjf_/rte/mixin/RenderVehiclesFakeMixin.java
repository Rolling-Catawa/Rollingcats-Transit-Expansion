package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.render.FakeConsistVehicles;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArraySet;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.data.VehicleExtension;
import org.mtr.mod.render.RenderVehicles;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = RenderVehicles.class, remap = false)
public abstract class RenderVehiclesFakeMixin {

    //#if MC>=12101
    //$$ @Redirect(method = "render", at = @At(value = "FIELD", target = "Lorg/mtr/client/MinecraftClientData;vehicles:Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectArraySet;", opcode = Opcodes.GETFIELD), require = 0)
    //#else
    @Redirect(method = "render", at = @At(value = "FIELD", target = "Lorg/mtr/mod/client/MinecraftClientData;vehicles:Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectArraySet;", opcode = Opcodes.GETFIELD), require = 0)
    //#endif
    private static ObjectArraySet<VehicleExtension> rte$withFreeConsists(MinecraftClientData data) {
        try {
            return FakeConsistVehicles.merge(data.vehicles);
        } catch (Throwable e) {
            return data.vehicles;
        }
    }
}
