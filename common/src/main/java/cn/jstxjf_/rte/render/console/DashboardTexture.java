package cn.jstxjf_.rte.render.console;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
//$$ import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.render.DriverDashboard;
import cn.jstxjf_.rte.scripting.util.client.GraphicsTexture;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;

public final class DashboardTexture {

    private static final long REPAINT_MILLIS = 50;
    private static final int SIZE_STEP = 32;
    private static final int MAX_WIDTH = 1600;
    private static final DashboardTexture DMI = new DashboardTexture("dmi");
    private static final DashboardTexture METRO = new DashboardTexture("metro");

    private final String name;
    private GraphicsTexture texture;
    private long paintedAt;
    private int generation;

    private DashboardTexture(String name) {
        this.name = name;
    }

    public static void draw(GuiGraphics graphics, DriverDashboard.State state, DashboardStyle style, int x, int y, int width, int height, double unitsToGuiPixels) {
        (style == DashboardStyle.DMI ? DMI : METRO).render(graphics, state, style, x, y, width, height, unitsToGuiPixels);
    }

    private void render(GuiGraphics graphics, DriverDashboard.State state, DashboardStyle style, int x, int y, int width, int height, double unitsToGuiPixels) {
        final double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        int pixelWidth = (int) Math.ceil(width * unitsToGuiPixels * guiScale / SIZE_STEP) * SIZE_STEP;
        pixelWidth = Math.max(SIZE_STEP * 4, Math.min(MAX_WIDTH, pixelWidth));
        final int pixelHeight = Math.max(1, (int) Math.round(pixelWidth * (double) height / width));
        if (texture == null || texture.isClosed() || texture.width != pixelWidth || texture.height != pixelHeight) {
            if (texture != null) {
                texture.close(0);
            }
            generation++;
            texture = new GraphicsTexture(pixelWidth, pixelHeight, cn.jstxjf_.rte.compat.McCompat.id("rte", "dashboard/" + name + "_" + generation));
            paintedAt = 0;
        }
        final long now = System.currentTimeMillis();
        if (now - paintedAt >= REPAINT_MILLIS) {
            paintedAt = now;
            try {
                DashboardPainter.prepare(texture.graphics, pixelWidth, pixelHeight);
                final DriverDashboard.Extras extras = state.extras() == null ? DriverDashboard.Extras.NONE : state.extras();
                if (style == DashboardStyle.DMI) {
                    DmiPainter.paint(texture.graphics, state, extras);
                } else {
                    MetroPainter.paint(texture.graphics, state, extras);
                }
                texture.upload();
            } catch (Throwable e) {
                cn.jstxjf_.rte.RTE.LOGGER.warn("[Dashboard] painting failed", e);
            }
        }
        RenderSystem.enableBlend();
        graphics.blit(texture.identifier, x, y, width, height, 0, 0, pixelWidth, pixelHeight, pixelWidth, pixelHeight);
    }
}
