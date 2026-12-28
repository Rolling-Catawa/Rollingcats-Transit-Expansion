import cn.jstxjf_.rte.util.GradeProfile;
import cn.jstxjf_.rte.util.NodeCompromise;

public class NodeCompromiseTest {

    private static void near(String name, double expected, double actual, double tolerance) {
        if (!(Math.abs(expected - actual) <= tolerance)) {
            throw new AssertionError(name + ": expected " + expected + ", actual " + actual);
        }
    }

    private static double[][] arc(double radius, double angle, double straight) {
        final double[][] points = new double[2][129];
        final double length = radius * angle + straight;
        for (int i = 0; i <= 128; i++) {
            final double distance = length * i / 128;
            final double turned = Math.min(distance / radius, angle);
            final double rest = Math.max(0, distance - radius * angle);
            points[0][i] = radius * Math.sin(turned) + rest * Math.cos(angle);
            points[1][i] = radius * (1 - Math.cos(turned)) + rest * Math.sin(angle);
        }
        return points;
    }

    private static double usableRadius(double average, double length, double far, double grade) {
        return GradeProfile.largestRadius(average, length, grade, far);
    }

    public static void main(String[] args) {
        near("smooth minimum", 1.2345, NodeCompromise.minimize(x -> (x - 1.2345) * (x - 1.2345), 0, 3, 90), 1E-5);
        near("corner minimum", 0.7, NodeCompromise.minimize(x -> Math.max(2 * (x - 0.7), 0.7 - x), 0, 3, 90), 1E-6);
        near("rejected side", 2, NodeCompromise.minimize(x -> x < 2 ? Double.POSITIVE_INFINITY : x, 0, 3, 90), 0.04);
        near("minimum at the edge", 3, NodeCompromise.minimize(x -> -x, 0, 3, 90), 1E-6);
        near("equal everywhere", 1.5, NodeCompromise.minimize(x -> 0, 0, 3, 90), 0.02);
        if (!Double.isNaN(NodeCompromise.minimize(x -> Double.NaN, 0, 3, 90))) {
            throw new AssertionError("no usable value");
        }

        final double[][] curve = arc(200, 0.4, 60);
        near("arc radius", 200, 1 / NodeCompromise.sharpestCurvature(curve[0], curve[1]), 0.5);
        near("straight", 0, NodeCompromise.sharpestCurvature(new double[]{0, 1, 2, 3}, new double[]{0, 2, 4, 6}), 1E-9);
        near("repeated points", 0, NodeCompromise.sharpestCurvature(new double[]{0, 0, 1, 2}, new double[]{0, 0, 0, 0}), 1E-9);

        near("equal rails", 0.02, NodeCompromise.grade(0.03, 100, 0.03, 0.01, 100, 0.01), 1E-5);
        near("same grade", 0.02, NodeCompromise.grade(0.02, 100, 0.02, 0.02, 300, 0.02), 1E-6);
        near("crest", 0, NodeCompromise.grade(0.03, 100, 0.03, -0.03, 100, -0.03), 1E-5);
        near("open far ends", 0.02, NodeCompromise.grade(0.03, 100, Double.NaN, 0.01, 100, Double.NaN), 1E-5);

        near("climbing on from level far ends", 0.03, NodeCompromise.grade(0.03, 100, 0, 0.03, 100, 0), 1E-4);
        final double uneven = NodeCompromise.grade(0.04, 300, 0, 0.01, 80, 0);
        final double balanced = Math.min(usableRadius(0.04, 300, 0, uneven), usableRadius(0.01, 80, 0, uneven));
        for (double grade = 0.01; grade <= 0.04; grade += 0.0005) {
            final double other = Math.min(usableRadius(0.04, 300, 0, grade), usableRadius(0.01, 80, 0, grade));
            if (other > balanced * 1.001) {
                throw new AssertionError("grade " + grade + " allows " + other + ", chosen " + uneven + " allows " + balanced);
            }
        }
        System.out.println("NodeCompromise PASS");
    }
}
