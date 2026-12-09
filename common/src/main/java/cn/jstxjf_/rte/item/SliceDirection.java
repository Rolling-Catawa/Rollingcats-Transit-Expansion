package cn.jstxjf_.rte.item;

public final class SliceDirection {

    private SliceDirection() {
    }

    public static boolean reversed(double lookX, double lookZ, double tangentX, double tangentZ) {
        return lookX * tangentX + lookZ * tangentZ < 0;
    }

    public static double railDistance(boolean reversed, double walked, double railLength) {
        return reversed ? railLength - walked : walked;
    }
}
