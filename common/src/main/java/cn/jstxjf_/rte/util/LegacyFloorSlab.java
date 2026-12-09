package cn.jstxjf_.rte.util;

import java.util.Arrays;
import java.util.List;

public final class LegacyFloorSlab {

    private static final double FLOOR_THICKNESS = 0.5;
    private static final double END_MARGIN = 2.5;
    private static final double MIN_PLAUSIBLE_FLOOR = 0.5;
    private static final double MAX_OUTLIER_FRACTION = 0.1;

    private LegacyFloorSlab() {
    }

    public static double[] fromDoorways(List<double[]> doorways, double width) {
        if (doorways == null || doorways.isEmpty()) {
            return null;
        }
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        final double[] bottoms = new double[doorways.size()];
        int index = 0;
        for (final double[] doorway : doorways) {
            minX = Math.min(minX, doorway[0]);
            maxX = Math.max(maxX, doorway[3]);
            bottoms[index++] = doorway[1];
            minZ = Math.min(minZ, doorway[2]);
            maxZ = Math.max(maxZ, doorway[5]);
        }
        if (width > 0) {
            final double halfWidth = width / 2;
            minX = Math.max(minX, -halfWidth);
            maxX = Math.min(maxX, halfWidth);
        }
        if (minX > maxX || minZ > maxZ) {
            return null;
        }
        Arrays.sort(bottoms, 0, index);
        int lowOutliers = 0;
        while (lowOutliers < index && bottoms[lowOutliers] < MIN_PLAUSIBLE_FLOOR) {
            lowOutliers++;
        }
        final boolean dropOutliers = lowOutliers < index && lowOutliers <= index * MAX_OUTLIER_FRACTION;
        final double floorY = bottoms[dropOutliers ? lowOutliers : 0];
        return new double[]{minX, floorY - FLOOR_THICKNESS, minZ - END_MARGIN, maxX, floorY, maxZ + END_MARGIN};
    }
}
