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

public final class MetroDisplay {

    public static final int WIDTH = 224;
    public static final int HEIGHT = 112;

    private static final int[] ATP_COLORS = {0xFF3DDC84, 0xFFFFD43B, 0xFFFF922B, 0xFFFF4D4D};
    private static final int LABEL = 0xFFC2C8D0;
    private static final float SWEEP = 270;

    private MetroDisplay() {
    }

    public static void render(GuiGraphics graphics, DriverDashboard.State state, int x, int y) {
        panel(graphics, x, y, WIDTH, HEIGHT, 0xFF525A64, 0xFF2A2F35);
        screw(graphics, x + 5, y + 5);
        screw(graphics, x + WIDTH - 5, y + 5);
        screw(graphics, x + 5, y + HEIGHT - 5);
        screw(graphics, x + WIDTH - 5, y + HEIGHT - 5);
        gauge(graphics, state, x + 56, y + 52, 45);
        right(graphics, state, x + 110, y);
        text(graphics, state.hints(), x + 8, y + HEIGHT - 8, 0.6F, 0xFF9AA2AC, false);
    }

    private static void gauge(GuiGraphics graphics, DriverDashboard.State state, float cx, float cy, float radius) {
        shadedDisc(graphics, cx, cy, radius + 2.5F, 0xFFE8ECF0, 0xFF5F666F);
        disc(graphics, cx, cy, radius, 0xFF08090B);
        shadedDisc(graphics, cx, cy, radius - 1, 0xFF20252B, 0xFF0B0D10);
        final double scale = DashboardModel.scaleMax(Math.max(state.topSpeedKph(), Double.isFinite(state.permittedKph()) ? state.permittedKph() : 0));
        final double major = majorStep(scale);
        if (Double.isFinite(state.permittedKph())) {
            arc(graphics, cx, cy, angle(state.permittedKph(), scale), angle(scale, scale), radius - 4, radius - 1.5F, 0xFFB3261E);
        }
        for (double value = 0; value <= scale + 1e-6; value += major / 2) {
            final boolean isMajor = Math.abs(value / major - Math.round(value / major)) < 1e-6;
            final float a = angle(value, scale);
            radial(graphics, cx, cy, a, radius - (isMajor ? 9 : 6), radius - 2, isMajor ? 0.6F : 0.35F, isMajor ? 0xFFF4F1E8 : 0xFFA8AEB6);
            if (isMajor) {
                text(graphics, Long.toString(Math.round(value)), pointX(cx, a, radius - 15), pointY(cy, a, radius - 15) - 2, 0.55F, 0xFFF4F1E8, true);
            }
        }
        if (Double.isFinite(state.targetKph())) {
            radial(graphics, cx, cy, angle(state.targetKph(), scale), radius - 9, radius - 1, 1F, 0xFF4FA3FF);
        }
        if (Double.isFinite(state.permittedKph())) {
            radial(graphics, cx, cy, angle(state.permittedKph(), scale), radius - 11, radius - 1, 1.2F, 0xFFFF3B30);
        }
        graphics.fill((int) cx - 15, (int) cy + 13, (int) cx + 15, (int) cy + 25, 0xFF1C2228);
        graphics.fill((int) cx - 14, (int) cy + 14, (int) cx + 14, (int) cy + 24, 0xFF061309);
        text(graphics, Long.toString(Math.round(Math.abs(state.speedKph()))), cx, cy + 15, 1F, 0xFF6CFF7A, true);
        text(graphics, "km/h", cx, cy + 27, 0.5F, LABEL, true);
        final float needleAngle = angle(Math.abs(state.speedKph()), scale);
        needle(graphics, cx + 0.8F, cy + 0.8F, needleAngle, 7, radius - 7, 1.7F, 0x70000000);
        needle(graphics, cx, cy, needleAngle, 7, radius - 7, 1.7F, 0xFFFFF1DA);
        shadedDisc(graphics, cx, cy, 4.5F, 0xFFDCE1E7, 0xFF59606A);
        disc(graphics, cx, cy, 1.6F, 0xFF262A2F);
    }

    private static void right(GuiGraphics graphics, DriverDashboard.State state, int x0, int y) {
        text(graphics, state.title(), x0, y + 6, 0.65F, LABEL, false);

        final List<String> ladder = DashboardModel.notchLadder();
        final int current = DashboardModel.ladderIndex(state.notch());
        final String label = ladder.get(current);
        text(graphics, I18n.get("gui.rte.dashboard.notch"), x0, y + 16, 0.6F, LABEL, false);
        graphics.fill(x0 - 1, y + 22, x0 + 47, y + 44, 0xFF101215);
        graphics.fillGradient(x0, y + 23, x0 + 46, y + 43, 0xFF0C1F14, 0xFF06120B);
        text(graphics, label, x0 + 23, y + 27, 1.6F, notchColor(label), true);
        for (int i = 0; i < ladder.size(); i++) {
            final int top = y + 16 + i * 2;
            final int color = notchColor(ladder.get(i));
            graphics.fill(x0 + 52, top, x0 + 58, top + 1, i == current ? color : darken(color, 0.65));
        }
        graphics.fill(x0 + 50, y + 16 + current * 2, x0 + 51, y + 17 + current * 2, 0xFFFFFFFF);

        text(graphics, I18n.get("gui.rte.dashboard.atp_short"), x0 + 76, y + 16, 0.6F, LABEL, true);
        if (state.atpLevel() >= 0) {
            final int color = ATP_COLORS[Math.min(3, state.atpLevel())];
            lamp(graphics, x0 + 76, y + 30, 6, color, true);
            text(graphics, I18n.get("gui.rte.dashboard.atp." + state.atpLevel()), x0 + 76, y + 40, 0.55F, color, true);
        } else {
            lamp(graphics, x0 + 76, y + 30, 6, 0xFF3DDC84, false);
            text(graphics, I18n.get("gui.rte.dashboard.atp.off"), x0 + 76, y + 40, 0.55F, LABEL, true);
        }
        if (Double.isFinite(state.permittedKph())) {
            text(graphics, I18n.get("gui.rte.dashboard.permitted", Math.round(state.permittedKph())), x0 + 76, y + 46, 0.55F, 0xFFFF6B60, true);
        }

        text(graphics, I18n.get("gui.rte.dashboard.reverser"), x0, y + 54, 0.6F, LABEL, false);
        final String[] names = {"F", "N", "R"};
        final int active = state.reverser() > 0 ? 0 : state.reverser() == 0 ? 1 : 2;
        for (int i = 0; i < 3; i++) {
            final float lampX = x0 + 6 + i * 15;
            lamp(graphics, lampX, y + 68, 4.5F, 0xFFFFB020, i == active);
            text(graphics, names[i], lampX, y + 75, 0.6F, i == active ? 0xFFFFD27A : LABEL, true);
        }

        final int switchX = x0 + 52;
        if (state.branches().isEmpty() || state.junctionDistance() < 0) {
            text(graphics, I18n.get("gui.rte.dashboard.no_switch"), switchX, y + 54, 0.6F, LABEL, false);
        } else {
            text(graphics, I18n.get("gui.rte.dashboard.switch", DashboardModel.distance(state.junctionDistance())), switchX, y + 54, 0.6F, LABEL, false);
            for (int i = 0; i < state.branches().size(); i++) {
                final int boxX = switchX + i * 18;
                final boolean selected = i == state.selected();
                graphics.fill(boxX, y + 62, boxX + 15, y + 76, 0xFF101215);
                graphics.fillGradient(boxX + 1, y + 63, boxX + 14, y + 75, selected ? 0xFFFFE27A : 0xFF3A3F46, selected ? 0xFFE0A800 : 0xFF23272C);
                text(graphics, arrow(state.branches().get(i)), boxX + 7.5F, y + 65, 1F, selected ? 0xFF1A1300 : 0xFFB8BEC6, true);
            }
        }
        if (Double.isFinite(state.targetKph()) && Double.isFinite(state.targetDistance())) {
            text(graphics, I18n.get("gui.rte.dashboard.target", Math.round(state.targetKph()), DashboardModel.distance(state.targetDistance())), x0, y + 86, 0.6F, 0xFF7FB8FF, false);
        }
    }

    private static float angle(double value, double scale) {
        return (float) (-SWEEP / 2 + SWEEP * DashboardModel.fraction(Math.max(0, value), scale));
    }
}
