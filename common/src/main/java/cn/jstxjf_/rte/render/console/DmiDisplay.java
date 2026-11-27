package cn.jstxjf_.rte.render.console;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.physics.DashboardModel;
import cn.jstxjf_.rte.render.DriverDashboard;
import net.minecraft.client.resources.language.I18n;

import java.util.List;

import static cn.jstxjf_.rte.render.console.ConsolePainter.*;

public final class DmiDisplay {

    public static final int WIDTH = 224;
    public static final int HEIGHT = 112;

    private static final int BACKGROUND = 0xFF031122;
    private static final int SHADOW = 0xFF08183A;
    private static final int GREY = 0xFFC3C3C3;
    private static final int MEDIUM_GREY = 0xFF969696;
    private static final int YELLOW = 0xFFDFDF00;
    private static final int ORANGE = 0xFFEA9100;
    private static final int RED = 0xFFBF0002;
    private static final float SWEEP = 288;
    private static final double DISTANCE_SCALE = 1000;

    private DmiDisplay() {
    }

    public static void render(GuiGraphics graphics, DriverDashboard.State state, int x, int y) {
        graphics.fill(x - 3, y - 3, x + WIDTH + 3, y + HEIGHT + 3, 0xFF1B1D20);
        graphics.fill(x - 2, y - 2, x + WIDTH + 2, y + HEIGHT + 2, 0xFF000000);
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, BACKGROUND);
        distance(graphics, state, x, y);
        gauge(graphics, state, x + 80, y + 52, 46);
        side(graphics, state, x + 150, y);
        graphics.fill(x, y + HEIGHT - 11, x + WIDTH, y + HEIGHT - 10, SHADOW);
        text(graphics, state.hints(), x + 4, y + HEIGHT - 8, 0.6F, MEDIUM_GREY, false);
    }

    private static int supervisionColor(int level) {
        return level <= 0 ? MEDIUM_GREY : level == 1 ? YELLOW : level == 2 ? ORANGE : RED;
    }

    private static void distance(GuiGraphics graphics, DriverDashboard.State state, int x, int y) {
        graphics.fill(x + 28, y, x + 29, y + HEIGHT - 11, SHADOW);
        final boolean hasTarget = Double.isFinite(state.targetDistance()) && state.targetDistance() >= 0;
        if (hasTarget) {
            text(graphics, Long.toString(Math.round(state.targetDistance() / 10) * 10), x + 14, y + 5, 0.65F, GREY, true);
        }
        final int top = y + 16;
        final int bottom = y + 94;
        final double[] marks = {0, 25, 50, 75, 100, 250, 500, 750, 1000};
        for (final double mark : marks) {
            final int markY = bottom - (int) Math.round((bottom - top) * logFraction(mark));
            final boolean major = mark == 0 || mark == 100 || mark == 1000;
            graphics.fill(x + (major ? 5 : 7), markY, x + 11, markY + 1, GREY);
        }
        if (hasTarget) {
            final int barTop = bottom - (int) Math.round((bottom - top) * logFraction(Math.min(DISTANCE_SCALE, state.targetDistance())));
            graphics.fill(x + 14, barTop, x + 21, bottom, GREY);
        }
    }

    private static void gauge(GuiGraphics graphics, DriverDashboard.State state, float cx, float cy, float radius) {
        final double scale = DashboardModel.scaleMax(Math.max(state.topSpeedKph(), Double.isFinite(state.permittedKph()) ? state.permittedKph() : 0));
        final double major = majorStep(scale);
        final int level = Math.max(0, state.atpLevel());
        final int supervision = supervisionColor(level);
        if (Double.isFinite(state.permittedKph())) {
            arc(graphics, cx, cy, angle(0, scale), angle(state.permittedKph(), scale), radius - 4, radius, supervision);
            radial(graphics, cx, cy, angle(state.permittedKph(), scale), radius - 4, radius + 4, 1.3F, supervision);
            if (Double.isFinite(state.targetKph()) && state.targetKph() < state.permittedKph()) {
                arc(graphics, cx, cy, angle(state.targetKph(), scale), angle(state.permittedKph(), scale), radius - 2, radius, YELLOW);
            }
        }
        for (double value = 0; value <= scale + 1e-6; value += major / 2) {
            final boolean isMajor = Math.abs(value / major - Math.round(value / major)) < 1e-6;
            final float a = angle(value, scale);
            radial(graphics, cx, cy, a, radius - (isMajor ? 12 : 9), radius - 5, isMajor ? 0.55F : 0.35F, GREY);
            if (isMajor) {
                text(graphics, Long.toString(Math.round(value)), pointX(cx, a, radius - 18), pointY(cy, a, radius - 18) - 2, 0.55F, GREY, true);
            }
        }
        final int needleColor = level == 0 ? GREY : supervision;
        needle(graphics, cx, cy, angle(Math.abs(state.speedKph()), scale), 0, radius - 6, 2.2F, needleColor);
        disc(graphics, cx, cy, 11, needleColor);
        text(graphics, Long.toString(Math.round(Math.abs(state.speedKph()))), cx, cy - 3.5F, 1F, 0xFF000000, true);
    }

    private static void side(GuiGraphics graphics, DriverDashboard.State state, int x0, int y) {
        graphics.fill(x0 - 1, y, x0, y + HEIGHT - 11, SHADOW);
        text(graphics, state.title(), x0 + 3, y + 4, 0.6F, GREY, false);

        final List<String> ladder = DashboardModel.notchLadder();
        final String label = ladder.get(DashboardModel.ladderIndex(state.notch()));
        box(graphics, x0 + 3, y + 13, 34, 20);
        text(graphics, label, x0 + 20, y + 17, 1.5F, notchColor(label), true);

        final String[] names = {"F", "N", "R"};
        final int active = state.reverser() > 0 ? 0 : state.reverser() == 0 ? 1 : 2;
        for (int i = 0; i < 3; i++) {
            final int boxX = x0 + 41 + (i % 2) * 15;
            final int boxY = y + 13 + (i / 2) * 11;
            graphics.fill(boxX, boxY, boxX + 13, boxY + 9, i == active ? GREY : SHADOW);
            text(graphics, names[i], boxX + 6.5F, boxY + 1.5F, 0.7F, i == active ? 0xFF000000 : MEDIUM_GREY, true);
        }

        final int atpY = y + 38;
        box(graphics, x0 + 3, atpY, 68, 13);
        if (state.atpLevel() >= 0) {
            final int level = state.atpLevel();
            text(graphics, I18n.get("gui.rte.dashboard.atp." + level), x0 + 37, atpY + 4, 0.6F, level == 0 ? GREY : supervisionColor(level), true);
        } else {
            text(graphics, I18n.get("gui.rte.dashboard.atp.off"), x0 + 37, atpY + 4, 0.6F, MEDIUM_GREY, true);
        }

        final int switchY = y + 56;
        if (state.branches().isEmpty() || state.junctionDistance() < 0) {
            text(graphics, I18n.get("gui.rte.dashboard.no_switch"), x0 + 3, switchY, 0.6F, MEDIUM_GREY, false);
            return;
        }
        text(graphics, I18n.get("gui.rte.dashboard.switch", DashboardModel.distance(state.junctionDistance())), x0 + 3, switchY, 0.6F, GREY, false);
        for (int i = 0; i < state.branches().size(); i++) {
            final int boxX = x0 + 3 + i * 22;
            final boolean selected = i == state.selected();
            graphics.fill(boxX, switchY + 8, boxX + 20, switchY + 24, selected ? GREY : SHADOW);
            text(graphics, arrow(state.branches().get(i)), boxX + 10, switchY + 12, 1F, selected ? 0xFF000000 : GREY, true);
        }
    }

    private static void box(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + width, y + height, SHADOW);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, BACKGROUND);
    }

    private static double logFraction(double distance) {
        return Math.log10(1 + Math.max(0, distance)) / Math.log10(1 + DISTANCE_SCALE);
    }

    private static float angle(double value, double scale) {
        return (float) (-SWEEP / 2 + SWEEP * DashboardModel.fraction(Math.max(0, value), scale));
    }
}
