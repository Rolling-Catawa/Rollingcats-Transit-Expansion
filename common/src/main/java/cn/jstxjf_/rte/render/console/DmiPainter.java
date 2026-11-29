package cn.jstxjf_.rte.render.console;

import cn.jstxjf_.rte.render.DriverDashboard;
import net.minecraft.client.resources.language.I18n;

import java.awt.Graphics2D;

import static cn.jstxjf_.rte.render.console.DashboardPainter.*;

public final class DmiPainter {

    private static final int BACKGROUND = 0xFF031122;
    private static final int PANEL = 0xFF0A1B33;
    private static final int CELL = 0xFF0E2647;
    private static final int GREY = 0xFFC3C3C3;
    private static final int DARK = 0xFF555555;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int YELLOW = 0xFFDFDF00;
    private static final int ORANGE = 0xFFEA9100;
    private static final int RED = 0xFFBF0002;
    private static final int GREEN = 0xFF3DDC97;
    private static final int BLUE = 0xFF58A6FF;
    private static final double MAX = 400;
    private static final double LINE_VOLTAGE = 27500;
    private static final double PLAN_X = 392;
    private static final double PLAN_W = 170;
    private static final double PLAN_BOTTOM = 330;
    private static final double PLAN_TOP = 30;

    private DmiPainter() {
    }

    public static void paint(Graphics2D g, DriverDashboard.State state, DriverDashboard.Extras extras) {
        fill(g, 0, 0, 800, 400, BACKGROUND);
        distanceBar(g, state);
        final String branch = branches(state);
        text(g, branch != null ? branch : state.title(), 70, 22, 16, true, branch != null ? YELLOW : GREY, 0);
        speedometer(g, state);
        planning(g, state, extras);
        doors(g, extras);
        pantographs(g, state, extras);
        data(g, state, extras);
    }

    private static int supervision(DriverDashboard.State state) {
        final double speed = Math.abs(state.speedKph());
        final double limit = state.permittedKph();
        if (Double.isFinite(limit) && speed > limit + 15) {
            return RED;
        }
        if (Double.isFinite(limit) && speed > limit) {
            return ORANGE;
        }
        if (Double.isFinite(state.targetKph()) && speed > state.targetKph()) {
            return YELLOW;
        }
        return GREY;
    }

    private static void distanceBar(Graphics2D g, DriverDashboard.State state) {
        final double distance = state.targetDistance();
        text(g, Double.isFinite(distance) ? String.valueOf(Math.round(distance / 10) * 10) : "", 30, 26, 15, true, GREY, 1);
        for (int i = 0; i <= 4; i++) {
            fill(g, 38, 320 - i * 65, 9, 2.5, GREY);
        }
        if (Double.isFinite(distance)) {
            final double h = 260 * Math.min(1, distance / 4000);
            fill(g, 20, 320 - h, 15, h, GREY);
        }
    }

    private static void speedometer(Graphics2D g, DriverDashboard.State state) {
        final double cx = 212;
        final double cy = 180;
        final double r = 148;
        final double speed = Math.abs(state.speedKph());
        final double limit = state.permittedKph();
        final int tone = supervision(state);
        if (Double.isFinite(limit)) {
            gaugeArc(g, cx, cy, r - 6, 0, limit, MAX, 12, DARK, false);
            final double from = Double.isFinite(state.targetKph()) ? Math.min(state.targetKph(), limit) : limit;
            gaugeArc(g, cx, cy, r - 6, from, limit, MAX, 12, tone == GREY ? WHITE : tone, false);
        }
        for (int k = 0; k <= MAX; k += 10) {
            final double a = gaugeAngle(k, MAX);
            final boolean major = k % 50 == 0;
            final double inner = r - (major ? 34 : 24);
            line(g, cx + Math.cos(a) * (r - 14), cy + Math.sin(a) * (r - 14), cx + Math.cos(a) * inner, cy + Math.sin(a) * inner, major ? 3 : 1.5F, GREY, false);
            if (k % 100 == 0) {
                text(g, String.valueOf(k), cx + Math.cos(a) * (r - 54), cy + Math.sin(a) * (r - 54), 20, true, GREY, 1);
            }
        }
        final int needle = tone == RED ? RED : tone == ORANGE ? ORANGE : GREY;
        final double a = gaugeAngle(speed, MAX);
        line(g, cx, cy, cx + Math.cos(a) * (r - 30), cy + Math.sin(a) * (r - 30), 8, needle, true);
        disc(g, cx, cy, 34, needle);
        text(g, String.valueOf(Math.round(speed)), cx, cy, 28, true, needle == GREY ? 0xFF000000 : WHITE, 1);
        frame(g, 70, 344, 74, 36, 2, GREY);
        text(g, state.atpLevel() < 0 ? "SB" : "C3", 107, 362, 18, true, GREY, 1);
        frame(g, 152, 344, 74, 36, 2, GREY);
        text(g, state.atpLevel() < 0 ? "OS" : "FS", 189, 362, 18, true, GREY, 1);
        if (Double.isFinite(state.targetKph())) {
            frame(g, 286, 344, 74, 36, 2, YELLOW);
            text(g, String.valueOf(Math.round(state.targetKph())), 323, 362, 19, true, YELLOW, 1);
        }
    }

    private static double planY(double distance) {
        return PLAN_BOTTOM - (PLAN_BOTTOM - PLAN_TOP) * Math.log(1 + Math.max(0, distance) / 250) / Math.log(33);
    }

    private static void planning(Graphics2D g, DriverDashboard.State state, DriverDashboard.Extras extras) {
        text(g, "0", PLAN_X - 8, PLAN_BOTTOM, 13, true, GREY, 2);
        for (final int mark : new int[]{500, 1000, 2000, 4000, 8000}) {
            fill(g, PLAN_X, planY(mark), PLAN_W, 1, DARK);
            text(g, String.valueOf(mark), PLAN_X - 8, planY(mark), 13, true, GREY, 2);
        }
        final double limit = state.permittedKph();
        if (Double.isFinite(limit)) {
            final double change = Double.isFinite(extras.nextLimitDistance()) ? Math.min(extras.nextLimitDistance(), 8000) : 8000;
            segment(g, 0, change, limit);
            if (Double.isFinite(extras.nextLimitKph()) && change < 8000) {
                segment(g, change, 8000, extras.nextLimitKph());
                text(g, I18n.get("gui.rte.dash.target") + " " + Math.round(extras.nextLimitKph()), PLAN_X + 8, planY(change) - 12, 14, true, YELLOW, 0);
            }
        }
        if (Double.isFinite(extras.gradePermille())) {
            final long grade = Math.round(extras.gradePermille());
            final int fillColor = grade >= 0 ? GREY : DARK;
            fill(g, PLAN_X + PLAN_W - 34, PLAN_TOP, 28, PLAN_BOTTOM - PLAN_TOP, fillColor);
            text(g, (grade > 0 ? "+" : "") + grade, PLAN_X + PLAN_W - 20, (PLAN_TOP + PLAN_BOTTOM) / 2, 14, true, grade >= 0 ? 0xFF000000 : WHITE, 1);
        }
        text(g, extras.nextStation() == null ? "" : I18n.get("gui.rte.dash.next") + " " + extras.nextStation(), PLAN_X, 350, 16, true, WHITE, 0);
        text(g, extras.nextStation() == null ? "" : distance(extras.nextStationDistance()), PLAN_X, 376, 15, true, GREY, 0);
    }

    private static void segment(Graphics2D g, double from, double to, double speed) {
        final double y1 = planY(from);
        final double y2 = planY(to);
        final double w = (PLAN_W - 40) * Math.min(1, speed / MAX);
        fill(g, PLAN_X, y2, w, y1 - y2, 0x2EFFFFFF);
        fill(g, PLAN_X + w - 2.5, y2, 2.5, y1 - y2, WHITE);
    }

    private static void header(Graphics2D g, double y, double h, String title, String status, int statusColor) {
        fill(g, 576, y, 216, h, PANEL);
        text(g, title, 588, y + 16, 15, true, GREY, 0);
        text(g, status, 782, y + 16, 15, true, statusColor, 2);
    }

    private static void doors(Graphics2D g, DriverDashboard.Extras extras) {
        final boolean open = MetroPainter.any(extras.doorLeft()) || MetroPainter.any(extras.doorRight());
        header(g, 8, 104, I18n.get("gui.rte.dash.doors"), extras.partsKnown() ? (open ? I18n.get("gui.rte.dash.doors_open") : I18n.get("gui.rte.dash.doors_locked")) : "—", open ? YELLOW : GREEN);
        cars(g, extras, 40, (i, x, y, w) -> {
            fill(g, x, y, w, 56, CELL);
            text(g, String.valueOf(i + 1), x + w / 2, y + 28, 13, true, GREY, 1);
            fill(g, x + 3, y + 4, w - 6, 6, flag(extras.doorLeft(), i) ? YELLOW : GREEN);
            fill(g, x + 3, y + 46, w - 6, 6, flag(extras.doorRight(), i) ? YELLOW : GREEN);
        });
    }

    private static void pantographs(Graphics2D g, DriverDashboard.State state, DriverDashboard.Extras extras) {
        final boolean live = MetroPainter.any(extras.pantograph());
        header(g, 118, 104, I18n.get("gui.rte.dash.pantograph"), live ? String.format(java.util.Locale.ROOT, "%.1f kV", LINE_VOLTAGE / 1000) : "0 kV", live ? GREEN : ORANGE);
        cars(g, extras, 150, (i, x, y, w) -> {
            fill(g, x, y + 30, w, 26, CELL);
            text(g, String.valueOf(i + 1), x + w / 2, y + 43, 13, true, GREY, 1);
            if (flag(extras.powered(), i)) {
                final boolean up = flag(extras.pantograph(), i);
                final int c = up ? GREEN : DARK;
                if (up) {
                    line(g, x + 4, y + 28, x + w / 2, y + 8, 2.5F, c, true);
                    line(g, x + w - 4, y + 28, x + w / 2, y + 8, 2.5F, c, true);
                    line(g, x + 5, y + 8, x + w - 5, y + 8, 2.5F, c, true);
                } else {
                    line(g, x + 4, y + 28, x + w - 4, y + 22, 2.5F, c, true);
                }
                disc(g, x + w - 5, y + 34, 3, BLUE);
            }
        });
    }

    private static void data(Graphics2D g, DriverDashboard.State state, DriverDashboard.Extras extras) {
        fill(g, 576, 228, 216, 164, PANEL);
        text(g, I18n.get("gui.rte.dash.data"), 588, 244, 15, true, GREY, 0);
        final boolean live = MetroPainter.any(extras.pantograph());
        final double current = live && Double.isFinite(extras.tractionN()) ? extras.tractionN() * Math.abs(state.speedKph()) / 3.6 / LINE_VOLTAGE : live ? Double.NaN : 0;
        final boolean braking = Double.isFinite(extras.brakeN()) && extras.brakeN() > 0;
        final String[][] items = {
            {I18n.get("gui.rte.dash.traction"), number(extras.tractionN() / 1000, " kN")},
            {I18n.get("gui.rte.dash.brake"), number(extras.brakeN() / 1000, " kN")},
            {I18n.get("gui.rte.dash.cylinder"), number(extras.cylinder() * 350, " kPa")},
            {I18n.get("gui.rte.dash.pipe"), number(Double.isFinite(extras.cylinder()) ? 600 - extras.cylinder() * 150 : Double.NaN, " kPa")},
            {I18n.get("gui.rte.dash.current"), number(current, " A")},
            {I18n.get("gui.rte.dash.mass"), number(extras.massKg() / 1000, " t")},
            {I18n.get("gui.rte.dash.consist"), extras.cars() > 0 ? extras.cars() + " / " + count(extras.powered()) + "M" : "—"},
            {I18n.get("gui.rte.dash.grade"), Double.isFinite(extras.gradePermille()) ? Math.round(extras.gradePermille()) + " ‰" : "—"}
        };
        for (int i = 0; i < items.length; i++) {
            final double y = 270 + i * 15.5;
            text(g, items[i][0], 588, y, 13, false, 0xFF8FA3BF, 0);
            final boolean warn = braking && (i == 1 || i == 2);
            text(g, items[i][1], 782, y, 14, true, warn ? ORANGE : i == 0 ? GREEN : WHITE, 2);
        }
    }

    private interface CarCell {
        void draw(int index, double x, double y, double w);
    }

    private static void cars(Graphics2D g, DriverDashboard.Extras extras, double y, CarCell cell) {
        final int count = Math.max(0, Math.min(extras.cars(), 16));
        if (count == 0) {
            text(g, "—", 684, y + 28, 16, true, DARK, 1);
            return;
        }
        final double total = 196;
        final double gap = count > 8 ? 2 : 4;
        final double w = (total - gap * (count - 1)) / count;
        for (int i = 0; i < count; i++) {
            cell.draw(i, 586 + i * (w + gap), y, w);
        }
    }

    private static boolean flag(boolean[] values, int index) {
        return values != null && index >= 0 && index < values.length && values[index];
    }

    private static int count(boolean[] values) {
        int count = 0;
        if (values != null) {
            for (final boolean value : values) {
                if (value) {
                    count++;
                }
            }
        }
        return count;
    }
}
