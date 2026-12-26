package cn.jstxjf_.rte.render.console;

import cn.jstxjf_.rte.physics.LineVoltage;
import cn.jstxjf_.rte.render.DriverDashboard;
import net.minecraft.client.resources.language.I18n;

import java.awt.Graphics2D;

import static cn.jstxjf_.rte.render.console.DashboardPainter.*;

public final class MetroPainter {

    private static final int BACKGROUND = 0xFF0E1116;
    private static final int PANEL = 0xFF161B22;
    private static final int TRACK = 0xFF232A33;
    private static final int LABEL = 0xFF8B949E;
    private static final int BRIGHT = 0xFFE6EDF3;
    private static final int GREEN = 0xFF3DDC97;
    private static final int AMBER = 0xFFFFB020;
    private static final int RED = 0xFFFF4D4F;
    private static final int BLUE = 0xFF58A6FF;

    private MetroPainter() {
    }

    public static void paint(Graphics2D g, DriverDashboard.State state, DriverDashboard.Extras extras) {
        round(g, 0, 0, 800, 400, 18, BACKGROUND);
        gauge(g, state);
        right(g, state, extras);
    }

    private static void gauge(Graphics2D g, DriverDashboard.State state) {
        round(g, 12, 12, 376, 376, 16, PANEL);
        final double cx = 200;
        final double cy = 210;
        final double r = 146;
        final double limit = state.permittedKph();
        final double max = scale(Math.max(state.topSpeedKph(), Double.isFinite(limit) ? limit : 0));
        final double speed = Math.abs(state.speedKph());
        final int tone = Double.isFinite(limit) && speed > limit + 5 ? RED : Double.isFinite(limit) && speed > limit ? AMBER : GREEN;
        gaugeArc(g, cx, cy, r, 0, max, max, 18, TRACK, true);
        gaugeArc(g, cx, cy, r, 0, speed, max, 18, tone, true);
        if (Double.isFinite(limit)) {
            gaugeArc(g, cx, cy, r + 18, limit, max, max, 7, RED, false);
        }
        final double step = max <= 120 ? 5 : 10;
        final double major = max <= 120 ? 20 : 50;
        for (double value = 0; value <= max + 1e-6; value += step) {
            final double a = gaugeAngle(value, max);
            final boolean isMajor = Math.abs(value / major - Math.round(value / major)) < 1e-6;
            final double inner = r - (isMajor ? 34 : 27);
            line(g, cx + Math.cos(a) * (r - 18), cy + Math.sin(a) * (r - 18), cx + Math.cos(a) * inner, cy + Math.sin(a) * inner, isMajor ? 3 : 1.8F, isMajor ? BRIGHT : 0xFF6E7681, false);
            if (isMajor) {
                text(g, String.valueOf(Math.round(value)), cx + Math.cos(a) * (r - 54), cy + Math.sin(a) * (r - 54), 18, true, 0xFFC9D1D9, 1);
            }
        }
        if (Double.isFinite(state.targetKph())) {
            final double a = gaugeAngle(state.targetKph(), max);
            triangle(g, cx + Math.cos(a) * (r + 10), cy + Math.sin(a) * (r + 10), cx + Math.cos(a - 0.06) * (r + 28), cy + Math.sin(a - 0.06) * (r + 28),
                cx + Math.cos(a + 0.06) * (r + 28), cy + Math.sin(a + 0.06) * (r + 28), BLUE);
        }
        text(g, String.valueOf(Math.round(speed)), cx, cy - 8, 80, true, tone == GREEN ? 0xFFFFFFFF : tone, 1);
        text(g, "km/h", cx, cy + 42, 18, true, LABEL, 1);
        round(g, cx - 64, cy + 112, 128, 38, 10, BACKGROUND);
        text(g, I18n.get("gui.rte.dash.limit") + " " + number(limit, ""), cx, cy + 131, 19, true, 0xFFFF7B72, 1);
    }

    private static void right(Graphics2D g, DriverDashboard.State state, DriverDashboard.Extras extras) {
        final double x = 400;
        round(g, x, 12, 388, 62, 14, PANEL);
        final String branch = branches(state);
        text(g, branch != null ? branch : state.title(), x + 18, 43, branch != null ? 19 : 22, true, branch != null ? AMBER : 0xFFFFFFFF, 0);
        final String atp = state.atpLevel() < 0 ? I18n.get("gui.rte.dash.atp_off") : "ATP";
        round(g, x + 290, 25, 84, 36, 9, state.atpLevel() < 0 ? 0xFF30363D : 0xFF238636);
        text(g, atp, x + 332, 43, 17, true, 0xFFFFFFFF, 1);

        round(g, x, 84, 388, 104, 14, PANEL);
        text(g, I18n.get("gui.rte.dash.target"), x + 18, 106, 16, false, LABEL, 0);
        text(g, number(state.targetKph(), " km/h"), x + 18, 142, 32, true, BLUE, 0);
        text(g, I18n.get("gui.rte.dash.distance"), x + 210, 106, 16, false, LABEL, 0);
        text(g, distance(state.targetDistance()), x + 210, 142, 32, true, 0xFFFFFFFF, 0);
        round(g, x + 18, 168, 352, 9, 4, TRACK);
        if (Double.isFinite(state.targetDistance())) {
            round(g, x + 18, 168, 352 * Math.max(0, 1 - Math.min(state.targetDistance(), 1000) / 1000), 9, 4, BLUE);
        }

        round(g, x, 198, 190, 190, 14, PANEL);
        text(g, I18n.get("gui.rte.dash.effort"), x + 16, 220, 16, false, LABEL, 0);
        final double effort = effort(state, extras);
        round(g, x + 16, 240, 30, 132, 7, TRACK);
        final double mid = 306;
        final double h = Math.abs(effort) * 62;
        fill(g, x + 19, effort >= 0 ? mid - h : mid, 24, h, effort >= 0 ? GREEN : AMBER);
        fill(g, x + 12, mid - 1.5, 38, 3, BRIGHT);
        text(g, (effort >= 0 ? "P " : "B ") + Math.round(Math.abs(effort) * 100) + "%", x + 60, 270, 30, true, effort >= 0 ? GREEN : AMBER, 0);
        text(g, I18n.get("gui.rte.dash.reverser") + " " + (state.reverser() > 0 ? "F" : state.reverser() < 0 ? "R" : "N"), x + 60, 312, 18, true, 0xFFC9D1D9, 0);
        text(g, number(extras.tractionN() / 1000, " kN"), x + 60, 346, 18, true, BRIGHT, 0);

        round(g, x + 198, 198, 190, 190, 14, PANEL);
        text(g, I18n.get("gui.rte.dash.next"), x + 214, 220, 16, false, LABEL, 0);
        text(g, extras.nextStation() == null ? "—" : extras.nextStation(), x + 214, 256, 28, true, 0xFFFFFFFF, 0);
        text(g, distance(extras.nextStationDistance()), x + 214, 290, 18, true, 0xFFC9D1D9, 0);
        final boolean left = any(extras.doorLeft());
        final boolean right = any(extras.doorRight());
        final String doors = left && right ? I18n.get("gui.rte.dash.doors_both") : left ? I18n.get("gui.rte.dash.doors_left") : right ? I18n.get("gui.rte.dash.doors_right") : I18n.get("gui.rte.dash.doors_closed");
        text(g, doors, x + 214, 324, 18, true, left || right ? AMBER : GREEN, 0);
        final boolean live = any(extras.pantograph());
        text(g, (live ? Math.round(LineVoltage.METRO.voltage(linePower(state, extras))) + " V" : "0 V") + "  " + number(current(LineVoltage.METRO, state, extras, live), " A"), x + 214, 356, 17, true, live ? BRIGHT : RED, 0);
    }

    static double effort(DriverDashboard.State state, DriverDashboard.Extras extras) {
        if (state.notch() > 0) {
            return Math.min(1, state.notch() / 5.0);
        }
        if (state.notch() < 0) {
            return -Math.min(1, -state.notch() / 7.0);
        }
        return 0;
    }

    static double linePower(DriverDashboard.State state, DriverDashboard.Extras extras) {
        return LineVoltage.power(extras.tractionN(), extras.brakeN(), state.speedKph());
    }

    static double current(LineVoltage line, DriverDashboard.State state, DriverDashboard.Extras extras, boolean live) {
        if (!live || !Double.isFinite(extras.tractionN())) {
            return live ? Double.NaN : 0;
        }
        return line.current(linePower(state, extras));
    }

    static boolean any(boolean[] values) {
        if (values == null) {
            return false;
        }
        for (final boolean value : values) {
            if (value) {
                return true;
            }
        }
        return false;
    }

    private static double scale(double top) {
        final double wanted = Math.max(80, top * 1.1);
        for (final double candidate : new double[]{80, 100, 120, 160, 200, 250, 300, 350, 400}) {
            if (candidate >= wanted) {
                return candidate;
            }
        }
        return 400;
    }
}
