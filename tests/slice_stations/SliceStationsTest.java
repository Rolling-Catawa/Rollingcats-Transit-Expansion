import cn.jstxjf_.rte.item.SliceStations;

import java.util.ArrayList;
import java.util.List;

public final class SliceStationsTest {

    private static int failures;

    public static void main(String[] args) {
        check("whole rail reaches the end", walk(0, null, null, 50, 1).equals(range(0, 50)));
        check("a rail shorter than one increment still gets a step", walk(0, null, null, 0.6, 1).equals(List.of(0.0)));
        check("the last short step is kept", walk(0, null, null, 2.5, 1).equals(List.of(0.0, 1.0, 2.0)));
        check("a length does not run past its end", walk(5, 2.5, null, 50, 1).equals(List.of(5.0, 6.0, 7.0)));
        check("the length is cut at the rail end", walk(48, 10.0, null, 50, 1).equals(List.of(48.0, 49.0)));
        check("repeats continue to the last one that fits", starts(0, 10.0, 5.0, 100).equals(List.of(0.0, 15.0, 30.0, 45.0, 60.0, 75.0, 90.0)));
        check("zero interval fills the rail", starts(0, 10.0, 0.0, 25).equals(List.of(0.0, 10.0, 20.0)));
        check("a repeat never begins at the rail end", starts(0, 10.0, 0.0, 20).equals(List.of(0.0, 10.0)));
        check("a start behind the rail end gives nothing", starts(60, 10.0, 5.0, 50).isEmpty());
        check("closing slice at the rail end", SliceStations.closesRail(50, 50) && !SliceStations.closesRail(49, 50));
        check("many tiny increments stay exact", walk(0, null, null, 30, 0.1).size() == 300);
        if (failures > 0) {
            System.out.println("SliceStationsTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("SliceStationsTest OK");
    }

    private static List<Double> range(int from, int to) {
        final List<Double> result = new ArrayList<>();
        for (int i = from; i < to; i++) {
            result.add((double) i);
        }
        return result;
    }

    private static List<Double> starts(double start, Double length, Double interval, double railLength) {
        final List<Double> result = new ArrayList<>();
        for (final double value : SliceStations.starts(start, length, interval, railLength)) {
            result.add(value);
        }
        return result;
    }

    private static List<Double> walk(double start, Double length, Double interval, double railLength, double increment) {
        final List<Double> result = new ArrayList<>();
        final double end = SliceStations.end(start, length, railLength);
        double distance = start;
        while (!SliceStations.reached(distance, end)) {
            result.add(distance);
            distance = SliceStations.next(distance, end, increment);
        }
        return result;
    }

    private static void check(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
