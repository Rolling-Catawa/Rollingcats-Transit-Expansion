package cn.jstxjf_.rte.render;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.render.console.DashboardStyle;
import cn.jstxjf_.rte.render.console.DmiDisplay;
import cn.jstxjf_.rte.render.console.MetroDisplay;

import java.util.List;

public final class DriverDashboard {

    private static final int MARGIN = 8;

    private DriverDashboard() {
    }

    public static void render(GuiGraphics graphics, State state) {
        final float scale = DashboardStyle.hudScale();
        if (scale <= 0) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(graphics.guiWidth() - MARGIN - 3 - width() * scale, graphics.guiHeight() - MARGIN - 3 - height() * scale, 0);
        graphics.pose().scale(scale, scale, 1);
        draw(graphics, state, 0, 0);
        graphics.pose().popPose();
    }

    public static void draw(GuiGraphics graphics, State state, int x, int y) {
        if (DashboardStyle.current() == DashboardStyle.DMI) {
            DmiDisplay.render(graphics, state, x, y);
        } else {
            MetroDisplay.render(graphics, state, x, y);
        }
    }

    public static int width() {
        return DashboardStyle.current() == DashboardStyle.DMI ? DmiDisplay.WIDTH : MetroDisplay.WIDTH;
    }

    public static int height() {
        return DashboardStyle.current() == DashboardStyle.DMI ? DmiDisplay.HEIGHT : MetroDisplay.HEIGHT;
    }

    public record State(String title, double speedKph, double permittedKph, double targetKph, double targetDistance, int atpLevel, double topSpeedKph,
                        int notch, int reverser, List<String> branches, int selected, double junctionDistance, String hints) {
    }
}
