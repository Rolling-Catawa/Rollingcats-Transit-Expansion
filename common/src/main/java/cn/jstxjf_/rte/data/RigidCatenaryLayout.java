package cn.jstxjf_.rte.data;

import java.util.ArrayList;
import java.util.List;

public final class RigidCatenaryLayout {

    public static final String NODE = "rigid_catenary_node";
    public static final String POST = "catenary_pole";
    public static final String BEAM_END = "catenary_pole_top_side";
    public static final String BEAM = "catenary_pole_top_middle";

    public static final int SOUTH = 0;
    public static final int WEST = 1;
    public static final int NORTH = 2;
    public static final int EAST = 3;

    private static final int ANGLES = 8;
    private static final double ANGLE_STEP = 22.5;

    private RigidCatenaryLayout() {
    }

    public record Part(int x, int y, int z, String block, int facing, boolean column) {
    }

    public static int angleIndex(double dx, double dz) {
        return Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dz, dx)) / ANGLE_STEP), ANGLES);
    }

    public static boolean axisAligned(int angleIndex) {
        return angleIndex % 4 == 0;
    }

    public static List<int[]> supportsBetween(int dx, int dz, double span) {
        final List<int[]> result = new ArrayList<>();
        final int units = greatestDivisor(Math.abs(dx), Math.abs(dz));
        if (units < 2 || !(span > 0)) {
            return result;
        }
        final int stepX = dx / units;
        final int stepZ = dz / units;
        final int bays = (int) Math.min(units, Math.ceil(Math.hypot(dx, dz) / span - 1E-6));
        int previous = 0;
        for (int i = 1; i < bays; i++) {
            final int unit = (int) Math.round((double) units * i / bays);
            if (unit > previous && unit < units) {
                result.add(new int[]{stepX * unit, stepZ * unit});
                previous = unit;
            }
        }
        return result;
    }

    public static List<Part> portal(int x, int beamY, int z, int angleIndex, int left, int right) {
        final List<Part> parts = new ArrayList<>();
        if (!axisAligned(angleIndex)) {
            return parts;
        }
        final boolean trackAlongX = angleIndex == 0;
        final int negative = trackAlongX ? NORTH : WEST;
        final int positive = trackAlongX ? SOUTH : EAST;
        final int from = -Math.max(1, left);
        final int to = Math.max(1, right);
        for (int i = from; i <= to; i++) {
            final int partX = trackAlongX ? x : x + i;
            final int partZ = trackAlongX ? z + i : z;
            if (i == from || i == to) {
                parts.add(new Part(partX, beamY, partZ, POST, negative, true));
            } else if (i == from + 1) {
                parts.add(new Part(partX, beamY, partZ, BEAM_END, negative, false));
            } else if (i == to - 1) {
                parts.add(new Part(partX, beamY, partZ, BEAM_END, positive, false));
            } else {
                parts.add(new Part(partX, beamY, partZ, BEAM, negative, false));
            }
        }
        return parts;
    }

    public static List<Part> truss(int fromX, int fromZ, int toX, int toZ, int y) {
        final List<Part> parts = new ArrayList<>();
        if (fromX != toX && fromZ != toZ) {
            return parts;
        }
        final int stepX = Integer.signum(toX - fromX);
        final int stepZ = Integer.signum(toZ - fromZ);
        final int length = Math.abs(toX - fromX) + Math.abs(toZ - fromZ);
        for (int i = 0; i <= length; i++) {
            parts.add(new Part(fromX + stepX * i, y, fromZ + stepZ * i, BEAM, stepX == 0 ? NORTH : EAST, false));
        }
        return parts;
    }

    private static int greatestDivisor(int a, int b) {
        return b == 0 ? a : greatestDivisor(b, a % b);
    }
}
