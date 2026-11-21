import cn.jstxjf_.rte.web.core.CrossingDetector;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class CrossingDetectorTest {

    public static void main(String[] args) {
        final CrossingDetector.RailLine eastWest = new CrossingDetector.RailLine("ew", new double[]{0, 64, 0, 50, 64, 0, 100, 64, 0});
        final CrossingDetector.RailLine northSouth = new CrossingDetector.RailLine("ns", new double[]{50, 64, -50, 50, 64, 50});
        final CrossingDetector.RailLine overpass = new CrossingDetector.RailLine("over", new double[]{30, 76, -50, 30, 76, 50});
        final CrossingDetector.RailLine branch = new CrossingDetector.RailLine("branch", new double[]{100, 64, 0, 150, 64, 40});
        final CrossingDetector.RailLine diagonal = new CrossingDetector.RailLine("diag", new double[]{55, 64, -20, 160, 64, 40});
        final Map<String, Set<String>> crossings = CrossingDetector.find(List.of(eastWest, northSouth, overpass, branch, diagonal));
        check(crossings.get("ew").contains("ns") && crossings.get("ns").contains("ew"), "rails crossing at the same height conflict both ways");
        check(!crossings.getOrDefault("ew", Set.of()).contains("over"), "a rail passing well above does not conflict");
        check(!crossings.getOrDefault("ew", Set.of()).contains("branch"), "rails that only meet at a shared end do not conflict");
        check(crossings.get("diag").contains("ew") && crossings.get("diag").contains("branch"), "a diagonal rail conflicts with every rail it cuts through");
        check(!crossings.getOrDefault("ns", Set.of()).contains("diag"), "rails that do not touch do not conflict");
        check(CrossingDetector.find(List.of(eastWest)).isEmpty(), "a single rail has no crossings");
        final CrossingDetector.RailLine fanA = new CrossingDetector.RailLine("fanA", new double[]{0, 64, 300, 5, 64, 300.4, 100, 64, 314});
        final CrossingDetector.RailLine fanB = new CrossingDetector.RailLine("fanB", new double[]{0, 64, 300, 5, 64, 299.6, 6, 64, 300.6, 100, 64, 320});
        check(!CrossingDetector.find(List.of(fanA, fanB)).containsKey("fanA"), "turnouts fanning out of one node are not a crossing even if their sampled lines touch");
        System.out.println("CrossingDetectorTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
