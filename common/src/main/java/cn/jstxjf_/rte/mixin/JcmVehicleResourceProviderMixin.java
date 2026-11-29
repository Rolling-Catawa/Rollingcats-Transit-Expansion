package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.data.GangwayPolicy;
import cn.jstxjf_.rte.util.JcmCompat;
import cn.jstxjf_.rte.util.LegacyScriptHandoff;
import com.google.gson.JsonObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.lx862.mtrscripting.mod.resource.VehicleResourceProvider", remap = false)
public abstract class JcmVehicleResourceProviderMixin {

    @Inject(method = "parseMtrResources", at = @At("HEAD"), require = 0)
    private void rte$leaveLegacyInlineScriptsToRte(JsonObject rootObject, boolean isLegacyResource, CallbackInfo ci) {
        if (isLegacyResource && !JcmCompat.shouldDisableRteJs()) {
            JcmCompat.recordHandoff(LegacyScriptHandoff.stripInlineScripts(rootObject));
        }
    }

    @Inject(method = "getVehicleScriptEntryId", at = @At("HEAD"), cancellable = true, require = 0)
    private void rte$preferRteForLegacyVehicle(String vehicleId, CallbackInfoReturnable<String> cir) {
        if (!JcmCompat.shouldDisableRteJs() && GangwayPolicy.isLegacyFormat(vehicleId)) {
            cir.setReturnValue(null);
        }
    }
}
