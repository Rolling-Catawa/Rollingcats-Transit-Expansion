import cn.jstxjf_.rte.util.LegacyFloorSlab;

import java.util.List;

public final class LegacyFloorSlabTest {

    private static int failures;

    public static void main(String[] args) {
        floorStaysInsideTheCarBody();
        floorKeepsDoorwayHeightAndEndMargin();
        lowOutlierDoorwaysAreIgnored();
        unknownWidthKeepsDoorwaySpan();
        noDoorwaysGiveNoFloor();
        if (failures > 0) {
            System.out.println("LegacyFloorSlabTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("LegacyFloorSlabTest OK");
    }

    private static double[] box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return new double[]{minX, minY, minZ, maxX, maxY, maxZ};
    }

    private static void floorStaysInsideTheCarBody() {
        final double[] slab = LegacyFloorSlab.fromDoorways(List.of(box(-1.6, 0.9, -10.29, -0.9, 3, -8.5), box(0.9, 0.9, 6, 1.6, 3, 8.44)), 2);
        check("min x clamped to half width", -1, slab[0]);
        check("max x clamped to half width", 1, slab[3]);
    }

    private static void floorKeepsDoorwayHeightAndEndMargin() {
        final double[] slab = LegacyFloorSlab.fromDoorways(List.of(box(-1.6, 0.9, -10.29, -0.9, 3, -8.5), box(0.9, 0.9, 6, 1.6, 3, 8.44)), 2);
        check("floor top at doorway bottom", 0.9, slab[4]);
        check("floor thickness", 0.4, slab[1]);
        check("front margin", -12.79, slab[2]);
        check("rear margin", 10.94, slab[5]);
    }

    private static void lowOutlierDoorwaysAreIgnored() {
        final List<double[]> doorways = new java.util.ArrayList<>();
        for (int i = 0; i < 10; i++) {
            doorways.add(box(-1.5, 1, i, 1.5, 3, i + 1));
        }
        doorways.add(box(-1.5, 0, 20, 1.5, 2, 21));
        check("outlier dropped", 1, LegacyFloorSlab.fromDoorways(doorways, 3)[4]);
    }

    private static void unknownWidthKeepsDoorwaySpan() {
        final double[] slab = LegacyFloorSlab.fromDoorways(List.of(box(-1.6, 1, 0, 1.6, 3, 1)), 0);
        check("no clamp without width", -1.6, slab[0]);
        check("no clamp without width max", 1.6, slab[3]);
    }

    private static void noDoorwaysGiveNoFloor() {
        if (LegacyFloorSlab.fromDoorways(List.of(), 2) != null) {
            failures++;
            System.out.println("FAIL empty doorways should give null");
        }
    }

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) > 1e-9) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " got " + actual);
        }
    }
}
