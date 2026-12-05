package cn.jstxjf_.rte.render.console;

//#if MC>=11903
import com.mojang.math.Axis;
//#else
//$$ import cn.jstxjf_.rte.compat.Axis;
//#endif
//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
//$$ import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

public final class ConsolePainter {

    private static final float FINE = 4F;

    private ConsolePainter() {
    }

    public static void disc(GuiGraphics graphics, float cx, float cy, float radius, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 0);
        graphics.pose().scale(1 / FINE, 1 / FINE, 1);
        final int r = Math.round(radius * FINE);
        for (int dy = -r; dy < r; dy += 2) {
            final double middle = dy + 1;
            final int half = (int) Math.round(Math.sqrt(Math.max(0, (double) r * r - middle * middle)));
            graphics.fill(-half, dy, half, dy + 2, color);
        }
        graphics.pose().popPose();
    }

    public static void shadedDisc(GuiGraphics graphics, float cx, float cy, float radius, int top, int bottom) {
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 0);
        graphics.pose().scale(1 / FINE, 1 / FINE, 1);
        final int r = Math.round(radius * FINE);
        for (int dy = -r; dy < r; dy += 2) {
            final double middle = dy + 1;
            final int half = (int) Math.round(Math.sqrt(Math.max(0, (double) r * r - middle * middle)));
            graphics.fill(-half, dy, half, dy + 2, mix(top, bottom, (dy + r) / (2.0 * r)));
        }
        graphics.pose().popPose();
    }

    public static void radial(GuiGraphics graphics, float cx, float cy, float degrees, float inner, float outer, float halfWidth, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 0);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        graphics.pose().scale(1 / FINE, 1 / FINE, 1);
        final int w = Math.max(1, Math.round(halfWidth * FINE));
        graphics.fill(-w, -Math.round(outer * FINE), w, -Math.round(inner * FINE), color);
        graphics.pose().popPose();
    }

    public static void needle(GuiGraphics graphics, float cx, float cy, float degrees, float tail, float length, float baseHalfWidth, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 0);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        graphics.pose().scale(1 / FINE, 1 / FINE, 1);
        final int top = Math.round(length * FINE);
        final int bottom = Math.round(tail * FINE);
        final int base = Math.round(baseHalfWidth * FINE);
        for (int y = -top; y < bottom; y += 2) {
            final double along = y < 0 ? (double) -y / top : 0;
            final int half = Math.max(1, (int) Math.round(base * (1 - along * 0.85)));
            graphics.fill(-half, y, half, y + 2, color);
        }
        graphics.pose().popPose();
    }

    public static void arc(GuiGraphics graphics, float cx, float cy, float fromDegrees, float toDegrees, float inner, float outer, int color) {
        if (toDegrees < fromDegrees) {
            return;
        }
        final float step = Math.max(0.6F, 90F / Math.max(8F, outer * 3F));
        for (float angle = fromDegrees; angle <= toDegrees; angle += step) {
            radial(graphics, cx, cy, angle, inner, outer, Math.max(0.6F, outer * (float) Math.toRadians(step) * 0.65F), color);
        }
    }

    public static void panel(GuiGraphics graphics, int x, int y, int width, int height, int top, int bottom) {
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF0B0C0E);
        graphics.fillGradient(x, y, x + width, y + height, top, bottom);
        graphics.fill(x, y, x + width, y + 1, 0x40FFFFFF);
        graphics.fill(x, y + height - 1, x + width, y + height, 0x50000000);
    }

    public static void screw(GuiGraphics graphics, float cx, float cy) {
        shadedDisc(graphics, cx, cy, 2.4F, 0xFFC9CED6, 0xFF5E646C);
        radial(graphics, cx, cy, 45, -1.8F, 1.8F, 0.3F, 0xFF3A3E44);
    }

    public static void lamp(GuiGraphics graphics, float cx, float cy, float radius, int color, boolean lit) {
        disc(graphics, cx, cy, radius + 1, 0xFF15171A);
        if (lit) {
            disc(graphics, cx, cy, radius + 2.5F, (color & 0x00FFFFFF) | 0x30000000);
            shadedDisc(graphics, cx, cy, radius, brighten(color, 0.35), color);
            disc(graphics, cx - radius * 0.3F, cy - radius * 0.35F, radius * 0.3F, 0x90FFFFFF);
        } else {
            shadedDisc(graphics, cx, cy, radius, darken(color, 0.55), darken(color, 0.8));
        }
    }

    public static void text(GuiGraphics graphics, String text, float x, float y, float scale, int color, boolean centered) {
        final Font font = Minecraft.getInstance().font;
        graphics.pose().pushPose();
        graphics.pose().translate(centered ? x - font.width(text) * scale / 2 : x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    public static int mix(int from, int to, double t) {
        final double clamped = Math.max(0, Math.min(1, t));
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            final int a = (from >>> shift) & 0xFF;
            final int b = (to >>> shift) & 0xFF;
            result |= ((int) Math.round(a + (b - a) * clamped) & 0xFF) << shift;
        }
        return result;
    }

    public static int darken(int color, double amount) {
        return mix(color, color & 0xFF000000, amount);
    }

    public static int brighten(int color, double amount) {
        return mix(color, color | 0x00FFFFFF, amount);
    }

    public static int notchColor(String label) {
        return label.startsWith("P") ? 0xFF3DDC84 : label.equals("N") ? 0xFFF2F4F7 : label.equals("EB") ? 0xFFFF4D4D : 0xFFFF9F2E;
    }

    public static double majorStep(double scale) {
        return scale <= 80 ? 10 : scale <= 200 ? 20 : scale <= 400 ? 50 : 100;
    }

    public static String arrow(String side) {
        final String lower = side.toLowerCase(java.util.Locale.ROOT);
        return lower.equals("left") ? "↖" : lower.equals("right") ? "↗" : "↑";
    }

    public static float pointX(float cx, float degrees, float radius) {
        return cx + (float) Math.sin(Math.toRadians(degrees)) * radius;
    }

    public static float pointY(float cy, float degrees, float radius) {
        return cy - (float) Math.cos(Math.toRadians(degrees)) * radius;
    }
}
