import cn.jstxjf_.rte.web.core.TrainSnapshot;

public class TrainSnapshotTest {

    public static void main(String[] args) {
        final TrainSnapshot.Car straight = TrainSnapshot.carFromBogies("car", 12, 3, new double[]{0, 64, 0, 10, 64, 0});
        check(near(straight.x(), 5) && near(straight.y(), 64) && near(straight.z(), 0), "centre is the average");
        check(near(straight.yaw(), 0), "pointing along +x");
        check(near(straight.length(), 12) && near(straight.width(), 3) && straight.vehicleId().equals("car"), "size and id kept");
        final TrainSnapshot.Car turned = TrainSnapshot.carFromBogies("car", 12, 3, new double[]{0, 0, 0, 0, 0, 10});
        check(near(turned.yaw(), Math.PI / 2), "pointing along +z");
        final TrainSnapshot.Car four = TrainSnapshot.carFromBogies("car", 12, 3, new double[]{0, 0, 0, 2, 0, 0, 8, 0, 0, 10, 0, 0});
        check(near(four.x(), 5), "average of four points");
        final TrainSnapshot.Car single = TrainSnapshot.carFromBogies("car", 12, 3, new double[]{3, 4, 5});
        check(near(single.yaw(), 0) && near(single.x(), 3), "single point");
        check(TrainSnapshot.empty("d").trains().isEmpty() && TrainSnapshot.empty("d").dimension().equals("d"), "empty snapshot");
        System.out.println("TrainSnapshotTest passed");
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-9;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
