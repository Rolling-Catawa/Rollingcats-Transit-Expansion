import cn.jstxjf_.rte.util.OrientedBox;
import cn.jstxjf_.rte.util.OrientedCollider;

import java.util.List;

public class OrientedColliderTest {

    private static final double EPS = 1e-6;

    public static void main(String[] args) {
        landsOnAxisAlignedTop();
        diagonalWallBlocksAndSlides();
        walkingAlongsideDiagonalWallIsFree();
        farAwayMovementIsUntouched();
        boundsEncloseRotatedBox();
        standingOnSlopeDoesNotCreep();
        System.out.println("OrientedColliderTest passed");
    }

    private static double[] feetBox(double x, double y, double z) {
        return new double[]{x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3};
    }

    private static double[] move(double[] box, double mx, double my, double mz, List<OrientedBox> boxes) {
        return OrientedCollider.collide(mx, my, mz, box[0], box[1], box[2], box[3], box[4], box[5], boxes);
    }

    private static void landsOnAxisAlignedTop() {
        final OrientedBox floor = OrientedBox.along(0, 0.5, 0, 0, 0, 1, 2, 0.5, 5);
        final double[] result = move(feetBox(0, 1.2, 0), 0, -0.5, 0, List.of(floor));
        check(Math.abs(result[1] - (-0.2)) < EPS, "should stop on top, got " + result[1]);
    }

    private static void diagonalWallBlocksAndSlides() {
        final double s = Math.sqrt(0.5);
        final OrientedBox wall = OrientedBox.along(0, 1, 0, s, 0, s, 0.25, 1, 10);
        final double startX = -1.2;
        final double startZ = 1.2;
        final double[] result = move(feetBox(startX, 0.5, startZ), 2, 0, 0, List.of(wall));
        final double endX = startX + result[0];
        final double endZ = startZ + result[2];
        final double side = Math.abs(-endX * s + endZ * s);
        check(side >= 0.25 + 0.3 - EPS, "should not penetrate the wall, side distance " + side);
        check(result[0] > 0.1 && result[2] > 0.1, "should slide along the wall, got " + result[0] + "," + result[2]);
    }

    private static void walkingAlongsideDiagonalWallIsFree() {
        final double s = Math.sqrt(0.5);
        final OrientedBox wall = OrientedBox.along(0, 1, 0, s, 0, s, 0.25, 1, 10);
        final double offset = 0.25 + 0.3 + 0.2;
        final double x = -offset * s;
        final double z = offset * s;
        final double[] result = move(feetBox(x, 0.5, z), 0.3 * s, 0, 0.3 * s, List.of(wall));
        check(result[0] == 0.3 * s && result[2] == 0.3 * s, "parallel walk should be untouched, got " + result[0] + "," + result[2]);
    }

    private static void farAwayMovementIsUntouched() {
        final OrientedBox box = OrientedBox.along(0, 0, 0, 1, 0, 0, 1, 1, 1);
        final double[] result = move(feetBox(20, 0, 20), 0.1, -0.08, 0.1, List.of(box));
        check(result[0] == 0.1 && result[1] == -0.08 && result[2] == 0.1, "far movement should be identical");
    }

    private static void boundsEncloseRotatedBox() {
        final double s = Math.sqrt(0.5);
        final OrientedBox box = OrientedBox.along(0, 0, 0, s, 0, s, 1, 1, 1);
        final double[] bounds = box.bounds();
        check(Math.abs(bounds[3] - 2 * s) < EPS && Math.abs(bounds[0] + 2 * s) < EPS, "x bounds should be +-sqrt2");
        check(Math.abs(bounds[4] - 1) < EPS, "y bounds should be 1");
    }

    private static void standingOnSlopeDoesNotCreep() {
        final OrientedBox slope = OrientedBox.along(0, 0, 0, 0, 0.1, 1, 2, 0.25, 5);
        final double topAtCenter = 0.25 / slope.uy();
        final double[] result = move(feetBox(0, topAtCenter, 0), 0, -0.08, 0, List.of(slope));
        check(Math.abs(result[0]) < 1e-9 && Math.abs(result[2]) < 1e-9, "gravity on a slope should not slide, got " + result[0] + "," + result[2]);
        check(Math.abs(result[1]) < 1e-9, "should rest on the slope, got " + result[1]);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
