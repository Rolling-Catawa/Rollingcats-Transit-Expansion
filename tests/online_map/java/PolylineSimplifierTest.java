import cn.jstxjf_.rte.web.core.PolylineSimplifier;

import java.util.Arrays;

public class PolylineSimplifierTest {

    public static void main(String[] args) {
        final double[] line = {0, 0, 0, 1, 0, 0, 2, 0, 0, 3, 0, 0, 4, 0, 0};
        check(Arrays.equals(PolylineSimplifier.simplify(line, 0.1), new double[]{0, 0, 0, 4, 0, 0}), "collinear points collapse");

        final double[] bent = {0, 0, 0, 1, 0, 1, 2, 0, 0};
        check(PolylineSimplifier.simplify(bent, 0.5).length == 9, "bend kept at small tolerance");
        check(PolylineSimplifier.simplify(bent, 2).length == 6, "bend dropped at large tolerance");

        final double[] single = {5, 6, 7};
        check(Arrays.equals(PolylineSimplifier.simplify(single, 1), single), "single point unchanged");

        final double[] original = bent.clone();
        PolylineSimplifier.simplify(bent, 2);
        check(Arrays.equals(bent, original), "input not modified");

        final int count = 10000;
        final double[] wave = new double[count * 3];
        for (int i = 0; i < count; i++) {
            wave[i * 3] = i * 0.1;
            wave[i * 3 + 1] = 64;
            wave[i * 3 + 2] = Math.sin(i * 0.01) * 20;
        }
        final double[] simplified = PolylineSimplifier.simplify(wave, 0.05);
        check(simplified.length < wave.length, "wave is simplified");
        check(simplified[0] == wave[0] && simplified[2] == wave[2], "wave keeps first point");
        final int last = simplified.length - 3;
        check(simplified[last] == wave[wave.length - 3] && simplified[last + 2] == wave[wave.length - 1], "wave keeps last point");

        check(PolylineSimplifier.LOD_TOLERANCES.length == 4, "four lod levels");
        check(PolylineSimplifier.LOD_TOLERANCES[0] == 0.05 && PolylineSimplifier.LOD_TOLERANCES[3] == 8.0, "lod tolerances");
        System.out.println("PolylineSimplifierTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
