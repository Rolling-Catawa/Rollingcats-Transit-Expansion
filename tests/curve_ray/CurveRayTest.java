import cn.jstxjf_.rte.util.CurveRay;

public final class CurveRayTest {

    private static int failures;

    public static void main(String[] args) {
        final CurveRay.Hit middle = hit(3000, 1500, 0, 1.5);
        check("middle of a 3000 m rail is found", middle != null && Math.abs(middle.along() - Math.sqrt(29)) < 0.6);
        check("a narrow limit works on a long rail", hit(3000, 1500.3, 0, 0.75) != null);
        check("short rail is found", hit(10, 5, 0, 1.5) != null);
        check("looking away misses", CurveRay.nearest(d -> new double[]{0, 0, d}, 3000, new double[]{2, 5, 1500}, new double[]{0, 1, 0}, 48, 1.5) == null);
        check("too far away misses", CurveRay.nearest(d -> new double[]{0, 0, d}, 3000, new double[]{0, 100, 1500}, new double[]{0, -1, 0}, 48, 1.5) == null);
        final int[] calls = {0};
        CurveRay.nearest(d -> {
            calls[0]++;
            return new double[]{0, 0, d};
        }, 3000, new double[]{0, 5, 1500}, new double[]{0, -1, 0}, 48, 1.5);
        check("a long rail needs few samples, used " + calls[0], calls[0] < 200);
        final double radius = 400;
        final CurveRay.Hit curved = CurveRay.nearest(d -> new double[]{radius * Math.cos(d / radius), 0, radius * Math.sin(d / radius)}, 1200,
            new double[]{radius * Math.cos(1.5), 4, radius * Math.sin(1.5)}, new double[]{0, -1, 0}, 48, 0.75);
        check("curved rail is found", curved != null && Math.abs(curved.along() - 4) < 0.1);
        if (failures > 0) {
            System.out.println("CurveRayTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("CurveRayTest OK");
    }

    private static CurveRay.Hit hit(double length, double z, double x, double limit) {
        final double norm = Math.sqrt(29);
        return CurveRay.nearest(d -> new double[]{x, 0, d}, length, new double[]{2, 5, z}, new double[]{-2 / norm, -5 / norm, 0}, 48, limit);
    }

    private static void check(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
