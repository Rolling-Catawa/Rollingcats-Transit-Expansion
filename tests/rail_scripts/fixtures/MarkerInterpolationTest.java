import cn.jstxjf_.rte.util.MarkerInterpolation;

public class MarkerInterpolationTest {

    public static void main(String[] args) {
        close(MarkerInterpolation.position(0, 0, 1000, 10, 4, 1100, 1150, 600), 5, 2, "half an interval after a sample shows the midpoint of the last two samples");
        close(MarkerInterpolation.position(0, 0, 1000, 10, 4, 1100, 1100, 600), 0, 0, "a fresh sample starts from the previous position, so nothing jumps");
        close(MarkerInterpolation.position(0, 0, 1000, 10, 4, 1100, 1400, 600), 10, 4, "a late sample never runs past the latest position");
        close(MarkerInterpolation.position(0, 0, 1000, 10, 4, 1000, 1050, 600), 10, 4, "samples with no time between them show the latest position");
        close(MarkerInterpolation.position(0, 0, 0, 10, 4, 1000, 1100, 600), 10, 4, "samples too far apart show the latest position");
        System.out.println("MarkerInterpolationTest passed");
    }

    private static void close(double[] actual, double x, double z, String message) {
        if (Math.abs(actual[0] - x) > 1e-9 || Math.abs(actual[1] - z) > 1e-9) {
            throw new AssertionError(message + ": " + actual[0] + "," + actual[1]);
        }
    }
}
