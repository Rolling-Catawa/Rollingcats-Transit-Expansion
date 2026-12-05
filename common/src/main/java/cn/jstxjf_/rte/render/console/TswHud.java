package cn.jstxjf_.rte.render.console;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
//$$ import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.physics.HandleState;
import cn.jstxjf_.rte.physics.HudRules;
import cn.jstxjf_.rte.render.FreeConsistClient;
import net.minecraft.client.resources.language.I18n;

import static cn.jstxjf_.rte.render.console.ConsolePainter.text;

public final class TswHud {

    public static final int WIDTH = 200;
    public static final int HEIGHT = 118;

    private static final int MARGIN = 8;
    private static final int BACKGROUND = 0xB0101418;
    private static final int LABEL = 0xFFB8C0CA;
    private static final int WARNING = 0xFFFFC83D;
    private static final int POWER_COLOR = 0xFF5BC77A;
    private static final int BRAKE_COLOR = 0xFFF0A040;
    private static final int EMERGENCY_COLOR = 0xFFE04848;
    private static final int TRACK = 0xFF2A2F36;
    private static final int BAR_X = 40;
    private static final int BAR_WIDTH = 100;

    private TswHud() {
    }

    public static void render(GuiGraphics graphics, FreeConsistClient.View view, HandleState handle, int reverser) {
        final float scale = DashboardStyle.hudScale();
        if (scale <= 0) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(graphics.guiWidth() - MARGIN - WIDTH * scale, graphics.guiHeight() - MARGIN - HEIGHT * scale, 0);
        graphics.pose().scale(scale, scale, 1);
        draw(graphics, view, handle, reverser);
        graphics.pose().popPose();
    }

    private static void draw(GuiGraphics graphics, FreeConsistClient.View view, HandleState handle, int reverser) {
        graphics.fill(0, 0, WIDTH, HEIGHT, BACKGROUND);
        final double speedKph = Math.abs(view.speed()) * 3.6;
        final double limit = view.limitKph();
        if (Double.isFinite(view.nextLimitKph())) {
            final boolean warn = HudRules.nextLimitWarns(limit, view.nextLimitKph(), view.nextLimitDistance());
            final boolean hidden = warn && HudRules.blinks(view.nextLimitDistance()) && (System.currentTimeMillis() / 500) % 2 == 1;
            if (!hidden) {
                text(graphics, I18n.get("gui.rte.tsw.ahead", Math.round(view.nextLimitKph())) + "  ▸ " + distance(view.nextLimitDistance()),
                    8, 7, 0.8F, warn ? WARNING : LABEL, false);
            }
        }
        final String speed = Long.toString(Math.round(speedKph));
        text(graphics, speed, 8, 20, 2.4F, HudRules.speedColor(speedKph, limit), false);
        text(graphics, "km/h", 70, 30, 0.7F, LABEL, false);
        if (Double.isFinite(limit) && limit > 0) {
            text(graphics, I18n.get("gui.rte.tsw.limit", Math.round(limit)), 110, 28, 0.85F, 0xFFFFFFFF, false);
        }
        if (view.platform() != null) {
            text(graphics, "▣ " + view.platform() + "  " + distance(view.platformDistance()), 8, 48, 0.8F, 0xFFFFFFFF, false);
        }
        if (Double.isFinite(view.gradePermille())) {
            final long grade = Math.round(view.gradePermille());
            text(graphics, I18n.get("gui.rte.tsw.grade", (grade > 0 ? "+" : "") + grade + "‰"), 8, 60, 0.75F, LABEL, false);
        }
        if (handle.expert()) {
            bar(graphics, 74, I18n.get("gui.rte.tsw.power"), handle.power(), view.appliedPower(), POWER_COLOR, false);
            bar(graphics, 88, I18n.get("gui.rte.tsw.brake"), handle.brake(), view.appliedBrake(), handle.emergency() ? EMERGENCY_COLOR : BRAKE_COLOR, handle.emergency());
        } else {
            combinedBar(graphics, 80, handle);
        }
        final String mode = I18n.get(handle.expert() ? "gui.rte.tsw.expert" : "gui.rte.tsw.simple");
        final String direction = I18n.get(reverser > 0 ? "gui.rte.tsw.forward" : reverser < 0 ? "gui.rte.tsw.backward" : "gui.rte.tsw.neutral");
        text(graphics, "[" + mode + "]  " + I18n.get("gui.rte.tsw.direction", direction), 8, 105, 0.75F, LABEL, false);
    }

    private static void bar(GuiGraphics graphics, int y, String label, double lever, double actual, int color, boolean emergency) {
        text(graphics, label, 8, y + 1, 0.7F, LABEL, false);
        graphics.fill(BAR_X, y, BAR_X + BAR_WIDTH, y + 8, TRACK);
        graphics.fill(BAR_X, y, BAR_X + (int) Math.round(BAR_WIDTH * clamp(lever)), y + 8, color);
        final String percent = emergency ? I18n.get("gui.rte.tsw.emergency") : Math.round(lever * 100) + "%";
        final String actualText = Double.isFinite(actual) ? " " + I18n.get("gui.rte.tsw.actual", Math.round(actual * 100) + "%") : "";
        text(graphics, percent + actualText, BAR_X + BAR_WIDTH + 4, y + 1, 0.65F, 0xFFFFFFFF, false);
    }

    private static void combinedBar(GuiGraphics graphics, int y, HandleState handle) {
        final int middle = BAR_X + BAR_WIDTH / 2;
        graphics.fill(BAR_X, y, BAR_X + BAR_WIDTH, y + 10, TRACK);
        graphics.fill(middle, y - 1, middle + 1, y + 11, 0xFFFFFFFF);
        final double value = handle.combined();
        final String label;
        if (handle.emergency()) {
            graphics.fill(BAR_X, y, BAR_X + BAR_WIDTH, y + 10, EMERGENCY_COLOR);
            label = I18n.get("gui.rte.tsw.emergency");
        } else if (value > 0) {
            graphics.fill(middle, y, middle + (int) Math.round(BAR_WIDTH / 2.0 * clamp(value)), y + 10, POWER_COLOR);
            label = I18n.get("gui.rte.tsw.power") + " " + Math.round(value * 100) + "%";
        } else if (value < 0) {
            graphics.fill(middle - (int) Math.round(BAR_WIDTH / 2.0 * clamp(-value)), y, middle, y + 10, BRAKE_COLOR);
            label = I18n.get("gui.rte.tsw.brake") + " " + Math.round(-value * 100) + "%";
        } else {
            label = "0%";
        }
        text(graphics, I18n.get("gui.rte.tsw.handle"), 8, y + 2, 0.65F, LABEL, false);
        text(graphics, label, BAR_X + BAR_WIDTH + 4, y + 2, 0.7F, 0xFFFFFFFF, false);
    }

    private static String distance(double meters) {
        if (!Double.isFinite(meters)) {
            return "";
        }
        return meters < 1000 ? Math.round(meters) + " m" : String.format(java.util.Locale.ROOT, "%.1f km", meters / 1000);
    }

    private static double clamp(double value) {
        return Double.isFinite(value) ? Math.max(0, Math.min(1, value)) : 0;
    }
}
