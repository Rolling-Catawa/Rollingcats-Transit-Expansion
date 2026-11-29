package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.data.GangwayPolicy;
import cn.jstxjf_.rte.util.JcmCompat;
import cn.jstxjf_.rte.util.LegacyScriptHandoff;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.Reader;

@Pseudo
@Mixin(targets = "com.lx862.mtrscripting.mod.resource.MTRContentResourceManager", remap = false)
public abstract class JcmMtrContentResourceManagerMixin {

    @Redirect(
        method = "lambda$readMtrCustomResources$3",
        at = @At(
            value = "INVOKE",
            target = "Lcom/google/gson/JsonParser;parse(Ljava/io/Reader;)Lcom/google/gson/JsonElement;"
        ),
        require = 0
    )
    private static JsonElement rte$leaveLegacyInlineScriptsToRte(JsonParser parser, Reader reader) {
        final JsonElement root = parser.parse(reader);
        if (JcmCompat.shouldDisableRteJs() || !root.isJsonObject()) {
            return root;
        }

        JcmCompat.recordHandoff(LegacyScriptHandoff.stripInlineScripts(root.getAsJsonObject()));
        return root;
    }

    @Inject(method = "getVehicleScriptEntryId", at = @At("HEAD"), cancellable = true, require = 0)
    private static void rte$preferRteForLegacyVehicle(
        String vehicleId,
        CallbackInfoReturnable<String> cir
    ) {
        if (!JcmCompat.shouldDisableRteJs() && GangwayPolicy.isLegacyFormat(vehicleId)) {
            cir.setReturnValue(null);
        }
    }
}
