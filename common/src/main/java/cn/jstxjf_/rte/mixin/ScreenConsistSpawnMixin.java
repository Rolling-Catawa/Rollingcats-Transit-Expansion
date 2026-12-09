package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.network.PacketConsistControl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.mtr.core.data.Siding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenConsistSpawnMixin {

    @Shadow
    public int height;

    @Shadow
    //#if MC>=11904
    protected abstract <T extends GuiEventListener & net.minecraft.client.gui.components.Renderable & NarratableEntry> T addRenderableWidget(T widget);
    //#else
    //$$ protected abstract <T extends GuiEventListener & net.minecraft.client.gui.components.Widget & NarratableEntry> T addRenderableWidget(T widget);
    //#endif

    @Inject(method = "init(Lnet/minecraft/client/Minecraft;II)V", at = @At("TAIL"))
    private void rte$addConsistSpawnButton(Minecraft minecraft, int screenWidth, int screenHeight, CallbackInfo ci) {
        if (!((Object) this instanceof org.mtr.mod.screen.SidingScreen) || !(rte$savedRail(this) instanceof Siding siding)) {
            return;
        }
        final long sidingId = siding.getId();
        final Screen screen = (Screen) (Object) this;
        final Button.OnPress onPress = button -> {
            cn.jstxjf_.rte.bridge.network.RteClientNetwork.sendToServer(new PacketConsistControl(PacketConsistControl.SPAWN, sidingId, 0));
            screen.onClose();
        };
        final Component label = Component.translatable("gui.rte.consist.spawn_button");
        //#if MC>=11903
        addRenderableWidget(Button.builder(label, onPress).bounds(8, this.height - 28, 140, 20).build());
        //#else
        //$$ addRenderableWidget(new Button(8, this.height - 28, 140, 20, label, onPress));
        //#endif
    }

    private static Object rte$savedRail(Object screen) {
        for (Class<?> type = screen.getClass(); type != null; type = type.getSuperclass()) {
            try {
                final java.lang.reflect.Field field = type.getDeclaredField("savedRailBase");
                field.setAccessible(true);
                return field.get(screen);
            } catch (NoSuchFieldException ignored) {
            } catch (ReflectiveOperationException | RuntimeException e) {
                return null;
            }
        }
        return null;
    }
}
