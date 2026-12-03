package cn.jstxjf_.rte.gui.imgui;

public final class UiScale {

    public static final double MIN = 0.75;
    public static final double MAX = 3;
    private static final double REFERENCE_HEIGHT = 1080;
    private static final double STEP = 0.25;

    private UiScale() {
    }

    public static double resolve(double configured, int framebufferHeight) {
        if (configured > 0) {
            return Math.max(MIN, Math.min(MAX, configured));
        }
        if (framebufferHeight <= 0) {
            return 1;
        }
        final double stepped = Math.floor(framebufferHeight / REFERENCE_HEIGHT / STEP) * STEP;
        return Math.max(1, Math.min(MAX, stepped));
    }
}
