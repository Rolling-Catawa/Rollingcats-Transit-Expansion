package cn.jstxjf_.rte.render;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.physics.DashboardModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.language.I18n;

import java.util.List;
import java.util.Locale;

public final class DriverDashboard {

    private static final int WIDTH = 262;
    private static final int HEIGHT = 104;
    private static final int MARGIN = 8;
    private static final int BACKGROUND = 0xD0101418;
    private static final int FRAME = 0xFF3A4654;
    private static final int LABEL = 0xFF8A97A6;
    private static final int TEXT = 0xFFF2F4F7;
    private static final int PERMITTED = 0xFFFF4D4D;
    private static final int TARGET = 0xFF4FA3FF;
    private static final int[] ATP_COLORS = {0xFF3DDC84, 0xFFFFD43B, 0xFFFF922B, 0xFFFF4D4D};
    private static final int CELL = 6;

    private DriverDashboard() {
    }

    public static void render(GuiGraphics graphics, State state) {
        final Minecraft minecraft = Minecraft.getInstance();
        final Font font = minecraft.font;
        final int x = MARGIN;
        final int y = graphics.guiHeight() - HEIGHT - MARGIN - 22;
        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, FRAME);
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, BACKGROUND);

        graphics.drawString(font, state.title, x + 6, y + 4, LABEL, false);
        speed(graphics, font, state, x + 6, y + 16);
        notches(graphics, font, state.notch, x + 128, y + 6);
        status(graphics, font, state, x + 172, y + 6);
        graphics.drawString(font, state.hints, x + 6, y + HEIGHT - 11, LABEL, false);
    }

    private static void speed(GuiGraphics graphics, Font font, State state, int x, int y) {
        final String value = Long.toString(Math.round(Math.abs(state.speedKph)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(2.4F, 2.4F, 1);
        graphics.drawString(font, value, 0, 0, TEXT, false);
        graphics.pose().popPose();
        graphics.drawString(font, "km/h", x + Math.round(font.width(value) * 2.4F) + 4, y + 12, LABEL, false);

        final int barX = x;
        final int barY = y + 28;
        final int barWidth = 112;
        final double scale = DashboardModel.scaleMax(Math.max(state.topSpeedKph, Double.isFinite(state.permittedKph) ? state.permittedKph : 0));
        final int fillColor = state.atpLevel >= 0 ? ATP_COLORS[Math.min(3, state.atpLevel)] : 0xFF3DDC84;
        graphics.fill(barX, barY, barX + barWidth, barY + 7, 0xFF262E38);
        graphics.fill(barX, barY, barX + (int) Math.round(barWidth * DashboardModel.fraction(Math.abs(state.speedKph), scale)), barY + 7, fillColor);
        marker(graphics, barX, barY, barWidth, scale, state.permittedKph, PERMITTED);
        marker(graphics, barX, barY, barWidth, scale, state.targetKph, TARGET);
        for (int tick = 0; tick <= 4; tick++) {
            final int tickX = barX + barWidth * tick / 4;
            graphics.fill(tickX, barY + 8, tickX + 1, barY + 10, LABEL);
        }
        graphics.drawString(font, "0", barX, barY + 11, LABEL, false);
        final String max = Long.toString(Math.round(scale));
        graphics.drawString(font, max, barX + barWidth - font.width(max), barY + 11, LABEL, false);

        final String permitted = Double.isFinite(state.permittedKph) ? Long.toString(Math.round(state.permittedKph)) : "--";
        graphics.drawString(font, I18n.get("gui.rte.dashboard.permitted", permitted), barX, barY + 22, PERMITTED, false);
        if (Double.isFinite(state.targetKph) && Double.isFinite(state.targetDistance)) {
            graphics.drawString(font, I18n.get("gui.rte.dashboard.target", Math.round(state.targetKph), DashboardModel.distance(state.targetDistance)), barX + 52, barY + 22, TARGET, false);
        }
    }

    private static void marker(GuiGraphics graphics, int barX, int barY, int barWidth, double scale, double kph, int color) {
        if (!Double.isFinite(kph)) {
            return;
        }
        final int markerX = barX + (int) Math.round(barWidth * DashboardModel.fraction(kph, scale));
        graphics.fill(markerX - 1, barY - 3, markerX + 1, barY + 10, color);
    }

    private static void notches(GuiGraphics graphics, Font font, int notch, int x, int y) {
        final List<String> ladder = DashboardModel.notchLadder();
        final int current = DashboardModel.ladderIndex(notch);
        for (int i = 0; i < ladder.size(); i++) {
            final String label = ladder.get(i);
            final int base = label.startsWith("P") ? 0xFF3DDC84 : label.equals("N") ? 0xFFF2F4F7 : label.equals("EB") ? 0xFFFF4D4D : 0xFFFF922B;
            final int color = i == current ? base : (base & 0x00FFFFFF) | 0x40000000;
            final int top = y + i * CELL;
            graphics.fill(x, top, x + 14, top + CELL - 1, color);
        }
        final int markerTop = y + current * CELL;
        graphics.fill(x - 3, markerTop, x - 1, markerTop + CELL - 1, TEXT);
        graphics.drawString(font, ladder.get(current), x + 18, markerTop - 1, TEXT, false);
    }

    private static void status(GuiGraphics graphics, Font font, State state, int x, int y) {
        final String[] reverser = {"F", "N", "R"};
        final int active = state.reverser > 0 ? 0 : state.reverser == 0 ? 1 : 2;
        for (int i = 0; i < 3; i++) {
            final int boxX = x + i * 18;
            graphics.fill(boxX, y, boxX + 15, y + 11, i == active ? 0xFFFFD43B : 0xFF262E38);
            graphics.drawString(font, reverser[i], boxX + 5, y + 2, i == active ? 0xFF101418 : LABEL, false);
        }

        final int lampY = y + 16;
        if (state.atpLevel >= 0) {
            final int color = ATP_COLORS[Math.min(3, state.atpLevel)];
            graphics.fill(x, lampY, x + 8, lampY + 8, color);
            graphics.drawString(font, I18n.get("gui.rte.dashboard.atp." + state.atpLevel), x + 12, lampY, color, false);
        } else {
            graphics.fill(x, lampY, x + 8, lampY + 8, 0xFF262E38);
            graphics.drawString(font, I18n.get("gui.rte.dashboard.atp.off"), x + 12, lampY, LABEL, false);
        }

        final int switchY = y + 32;
        if (state.branches.isEmpty() || state.junctionDistance < 0) {
            graphics.drawString(font, I18n.get("gui.rte.dashboard.no_switch"), x, switchY, LABEL, false);
            return;
        }
        graphics.drawString(font, I18n.get("gui.rte.dashboard.switch", DashboardModel.distance(state.junctionDistance)), x, switchY, LABEL, false);
        for (int i = 0; i < state.branches.size(); i++) {
            final String side = state.branches.get(i).toLowerCase(Locale.ROOT);
            final String arrow = side.equals("left") ? "↖" : side.equals("right") ? "↗" : "↑";
            final int boxX = x + i * 22;
            final boolean selected = i == state.selected;
            graphics.fill(boxX, switchY + 12, boxX + 18, switchY + 26, selected ? 0xFFFFD43B : 0xFF262E38);
            graphics.drawString(font, arrow, boxX + 6, switchY + 15, selected ? 0xFF101418 : TEXT, false);
        }
    }

    public record State(String title, double speedKph, double permittedKph, double targetKph, double targetDistance, int atpLevel, double topSpeedKph,
                        int notch, int reverser, List<String> branches, int selected, double junctionDistance, String hints) {
    }
}
