import cn.jstxjf_.rte.util.LegacyObjPositions;

public final class LegacyObjPositionsTest {

    private static int failures;

    public static void main(String[] args) {
        same("plain part flips z into the OBJ model space", new double[]{160, 16}, LegacyObjPositions.of(160, -16, false, false));
        same("plain part on a reversed car", new double[]{160, -16}, LegacyObjPositions.of(160, -16, false, true));
        same("mirrored part cancels the second x flip of the OBJ rotation", new double[]{-480, -16}, LegacyObjPositions.of(480, -16, true, false));
        check("mirrored part on a reversed car keeps the MTR conversion", LegacyObjPositions.of(480, -16, true, true) == null);
        same("mirror lands where NTE puts it", nte(true, 480, -16, 3, 5), mtrFlipped(LegacyObjPositions.of(480, -16, true, false), 3, 5));
        same("plain lands where NTE puts it", nte(false, 160, -16, 3, 5), mtrPlain(LegacyObjPositions.of(160, -16, false, false), 3, 5));
        same("MTR 4.1 mirror lands where NTE puts it", nte(true, 480, -16, 3, 5), stored(true, LegacyObjPositions.ofSingleFlip(480, -16, true, false), 3, 5));
        same("MTR 4.1 plain lands where NTE puts it", nte(false, 160, -16, 3, 5), stored(false, LegacyObjPositions.ofSingleFlip(160, -16, false, false), 3, 5));
        check("MTR 4.1 mirrored part on a reversed car keeps the MTR conversion", LegacyObjPositions.ofSingleFlip(480, -16, true, true) == null);
        // Non-zero longitudinal position on a middle-only body part. Before the
        // 4.1 single-flip fix, an unchanged stored z landed on the opposite end.
        same("longitudinal middle-body offset survives the 4.1 transform",
            new double[]{3, 229}, stored(false, LegacyObjPositions.ofSingleFlip(0, 224, false, false), 3, 5));
        same("reversed position remains symmetric in 4.1",
            new double[]{-3, -229}, stored(true, LegacyObjPositions.ofSingleFlip(0, 224, false, true), 3, 5));
        for (final String sample : args) {
            final String[] pair = sample.split(",");
            final double x = Double.parseDouble(pair[0]);
            final double z = Double.parseDouble(pair[1]);
            same("local middle-only part", nte(false, x, z, 3, 5),
                stored(false, LegacyObjPositions.ofSingleFlip(x, z, false, false), 3, 5));
            same("local middle-only part reversed", new double[]{-3-x, -5-z},
                stored(true, LegacyObjPositions.ofSingleFlip(x, z, false, true), 3, 5));
        }
        if (args.length > 0) {
            System.out.println("Verified " + args.length + " local non-mirrored middle-only placements in both orientations");
        }
        if (failures > 0) {
            System.out.println("LegacyObjPositionsTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("LegacyObjPositionsTest OK");
    }

    private static double[] nte(boolean mirror, double x, double z, double vx, double vz) {
        return mirror ? new double[]{-vx - x, -vz + z} : new double[]{vx + x, vz + z};
    }

    private static double[] mtrPlain(double[] value, double vx, double vz) {
        final double[] placed = {vx + value[0], -vz + value[1]};
        return new double[]{placed[0], -placed[1]};
    }

    private static double[] mtrFlipped(double[] value, double vx, double vz) {
        final double[] translated = {vx - value[0], -vz + value[1]};
        final double[] placed = {-translated[0], -translated[1]};
        return new double[]{placed[0], -placed[1]};
    }

    private static double[] stored(boolean flipped, double[] value, double vx, double vz) {
        return flipped ? new double[]{-vx - value[0], -vz - value[1]} : new double[]{vx + value[0], vz - value[1]};
    }

    private static void same(String name, double[] expected, double[] actual) {
        if (actual == null || Math.abs(expected[0] - actual[0]) > 1e-9 || Math.abs(expected[1] - actual[1]) > 1e-9) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + java.util.Arrays.toString(expected) + " got " + java.util.Arrays.toString(actual));
        }
    }

    private static void check(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
