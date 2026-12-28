package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.data.ScriptedCustomTrains;
import cn.jstxjf_.rte.util.JcmCompat;
import cn.jstxjf_.rte.util.LegacyScriptHandoff;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Pseudo
@Mixin(targets = "com.lx862.mtrscripting.mod.resource.VehicleResourceProvider", remap = false)
public abstract class JcmVehicleResourceProviderMixin {

    @Unique
    private Set<String> rte$sharedScripts = Set.of();

    @Inject(method = "reset", at = @At("RETURN"), require = 0)
    private void rte$refreshSharedScripts(CallbackInfo ci) {
        final Minecraft client = Minecraft.getInstance();
        rte$sharedScripts = client == null || JcmCompat.shouldDisableRteJs()
            ? Set.of() : ScriptedCustomTrains.sharedLegacyScripts(client.getResourceManager());
    }

    @Inject(method = "parseMtrResources", at = @At("HEAD"), require = 0)
    private void rte$leaveLegacyInlineScriptsToRte(JsonObject rootObject, boolean isLegacyResource, CallbackInfo ci) {
        if (isLegacyResource && !JcmCompat.shouldDisableRteJs()) {
            JcmCompat.recordHandoff(LegacyScriptHandoff.stripInlineScripts(rootObject, rte$sharedScripts));
        }
    }

    @Inject(method = "getVehicleScriptEntryId", at = @At("HEAD"), cancellable = true, require = 0)
    private void rte$preferRteForLegacyVehicle(String vehicleId, CallbackInfoReturnable<String> cir) {
        if (JcmCompat.rteOwnsLegacyScript(vehicleId)) {
            cir.setReturnValue(null);
        }
    }
}
