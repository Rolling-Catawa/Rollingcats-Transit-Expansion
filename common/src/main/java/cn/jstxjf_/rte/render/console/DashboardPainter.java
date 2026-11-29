package cn.jstxjf_.rte.render.console;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Locale;

public final class DashboardPainter {

    public static final double LOGICAL_WIDTH = 800;
    public static final double LOGICAL_HEIGHT = 400;

    private static Font base;

    private DashboardPainter() {
    }

    public static void prepare(Graphics2D g, int pixelWidth, int pixelHeight) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setTransform(new java.awt.geom.AffineTransform());
        g.setComposite(java.awt.AlphaComposite.Src);
        g.setColor(new Color(0, 0, 0, 0));
        g.fillRect(0, 0, pixelWidth, pixelHeight);
        g.setComposite(java.awt.AlphaComposite.SrcOver);
        g.scale(pixelWidth / LOGICAL_WIDTH, pixelHeight / LOGICAL_HEIGHT);
    }

    public static Font font(float size, boolean bold) {
        if (base == null) {
            Font loaded;
            try {
                loaded = cn.jstxjf_.rte.scripting.util.client.ScriptResourceUtilClient.getSystemFont("Noto Sans");
            } catch (Throwable e) {
                loaded = null;
            }
            base = loaded == null ? new Font(Font.SANS_SERIF, Font.PLAIN, 1) : loaded;
        }
        return base.deriveFont(bold ? Font.BOLD : Font.PLAIN, size);
    }

    public static Color color(int argb) {
        return new Color(argb, true);
    }

    public static void text(Graphics2D g, String text, double x, double y, float size, boolean bold, int argb, int align) {
        if (text == null || text.isEmpty()) {
            return;
        }
        g.setFont(font(size, bold));
        g.setColor(color(argb));
        final FontMetrics metrics = g.getFontMetrics();
        final double width = metrics.stringWidth(text);
        final double left = align == 0 ? x : align == 1 ? x - width / 2 : x - width;
        final double baseline = y + (metrics.getAscent() - metrics.getDescent()) / 2.0;
        g.drawString(text, (float) left, (float) baseline);
    }

    public static void fill(Graphics2D g, double x, double y, double w, double h, int argb) {
        g.setColor(color(argb));
        g.fill(new Rectangle2D.Double(x, y, w, h));
    }

    public static void round(Graphics2D g, double x, double y, double w, double h, double r, int argb) {
        g.setColor(color(argb));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2));
    }

    public static void frame(Graphics2D g, double x, double y, double w, double h, float width, int argb) {
        g.setColor(color(argb));
        g.setStroke(new BasicStroke(width));
        g.draw(new Rectangle2D.Double(x + width / 2, y + width / 2, w - width, h - width));
    }

    public static void line(Graphics2D g, double x1, double y1, double x2, double y2, float width, int argb, boolean roundCap) {
        g.setColor(color(argb));
        g.setStroke(new BasicStroke(width, roundCap ? BasicStroke.CAP_ROUND : BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    public static void disc(Graphics2D g, double cx, double cy, double r, int argb) {
        g.setColor(color(argb));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
    }

    public static double gaugeAngle(double value, double max) {
        return Math.PI * 0.75 + Math.PI * 1.5 * Math.max(0, Math.min(value, max)) / max;
    }

    public static void gaugeArc(Graphics2D g, double cx, double cy, double r, double from, double to, double max, float width, int argb, boolean roundCap) {
        if (!(to > from)) {
            return;
        }
        final double start = Math.toDegrees(gaugeAngle(from, max));
        final double end = Math.toDegrees(gaugeAngle(to, max));
        g.setColor(color(argb));
        g.setStroke(new BasicStroke(width, roundCap ? BasicStroke.CAP_ROUND : BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, -start, -(end - start), Arc2D.OPEN));
    }

    public static void triangle(Graphics2D g, double x1, double y1, double x2, double y2, double x3, double y3, int argb) {
        final Path2D.Double path = new Path2D.Double();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        path.closePath();
        g.setColor(color(argb));
        g.fill(path);
    }

    public static String branches(cn.jstxjf_.rte.render.DriverDashboard.State state) {
        if (state.branches() == null || state.branches().isEmpty()) {
            return null;
        }
        final StringBuilder builder = new StringBuilder(net.minecraft.client.resources.language.I18n.get("gui.rte.console.switch"));
        builder.append(' ').append(distance(state.junctionDistance())).append("  ");
        for (int i = 0; i < state.branches().size(); i++) {
            final String arrow = ConsolePainter.arrow(state.branches().get(i));
            builder.append(i == state.selected() ? "[" + arrow + "]" : " " + arrow + " ");
        }
        return builder.toString();
    }

    public static String distance(double meters) {
        if (!Double.isFinite(meters) || meters < 0) {
            return "—";
        }
        return meters < 1000 ? Math.round(meters) + " m" : String.format(Locale.ROOT, "%.1f km", meters / 1000);
    }

    public static String number(double value, String unit) {
        return Double.isFinite(value) ? Math.round(value) + unit : "—";
    }
}
