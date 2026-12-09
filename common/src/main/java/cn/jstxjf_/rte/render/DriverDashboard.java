package cn.jstxjf_.rte.render;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
//$$ import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.render.console.DashboardStyle;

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
        draw(graphics, state, 0, 0, width(), height(), scale);
        graphics.pose().popPose();
    }

    public static void draw(GuiGraphics graphics, State state, int x, int y, int width, int height, double unitsToGuiPixels) {
        cn.jstxjf_.rte.render.console.DashboardTexture.draw(graphics, state, DashboardStyle.current(), x, y, width, height, unitsToGuiPixels);
    }

    public static int width() {
        return HUD_WIDTH;
    }

    public static int height() {
        return HUD_HEIGHT;
    }

    private static final int HUD_WIDTH = 320;
    private static final int HUD_HEIGHT = 160;

    public record State(String title, double speedKph, double permittedKph, double targetKph, double targetDistance, int atpLevel, double topSpeedKph,
                        int notch, int reverser, List<String> branches, int selected, double junctionDistance, String hints, Extras extras) {

        public State(String title, double speedKph, double permittedKph, double targetKph, double targetDistance, int atpLevel, double topSpeedKph,
                     int notch, int reverser, List<String> branches, int selected, double junctionDistance, String hints) {
            this(title, speedKph, permittedKph, targetKph, targetDistance, atpLevel, topSpeedKph, notch, reverser, branches, selected, junctionDistance, hints, Extras.NONE);
        }
    }

    public record Extras(int cars, boolean[] powered, boolean[] doorLeft, boolean[] doorRight, boolean[] pantograph, double massKg, double tractionN,
                         double brakeN, double cylinder, double gradePermille, String nextStation, double nextStationDistance, double nextLimitKph,
                         double nextLimitDistance, boolean partsKnown) {

        public static final Extras NONE = new Extras(0, null, null, null, null, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN,
            null, Double.NaN, Double.NaN, Double.NaN, false);
    }
}
