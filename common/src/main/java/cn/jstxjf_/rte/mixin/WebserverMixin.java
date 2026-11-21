package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.web.RteWebServlet;
import org.mtr.core.servlet.Webserver;
import org.mtr.libraries.org.eclipse.jetty.servlet.ServletHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Webserver.class, remap = false)
public abstract class WebserverMixin {

    @Inject(method = "start", at = @At("HEAD"), require = 0)
    private void rte$mountOnlineMap(CallbackInfo ci) {
        try {
            final ServletHolder holder = new ServletHolder(new RteWebServlet());
            holder.setAsyncSupported(true);
            ((Webserver) (Object) this).addServlet(holder, "/rte/*");
            cn.jstxjf_.rte.web.WebSnapshotService.markMounted();
            RTE.LOGGER.info("[WebMap] mounted at /rte/");
        } catch (Throwable e) {
            RTE.LOGGER.warn("[WebMap] failed to mount", e);
        }
    }
}
