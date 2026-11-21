import cn.jstxjf_.rte.web.core.RailRouteColors;

import java.util.List;
import java.util.Map;

public class RailRouteColorsTest {

    public static void main(String[] args) {
        final RailRouteColors.RouteUse local = new RailRouteColors.RouteUse(2, "外环普通|Outer Local", 0x00FF00, 8, List.of("main", "loop", "shared"));
        final RailRouteColors.RouteUse express = new RailRouteColors.RouteUse(1, "外环快车|Outer Express", 0xFF0000, 4, List.of("main", "shared", "bypass"));
        final Map<String, Integer> colors = RailRouteColors.assign(List.of(express, local));
        check(colors.get("loop") == 0x00FF00 && colors.get("bypass") == 0xFF0000, "rails used by one route take its colour");
        check(colors.get("main") == 0x00FF00 && colors.get("shared") == 0x00FF00, "between equally long names the route with more stops wins");

        final RailRouteColors.RouteUse line = new RailRouteColors.RouteUse(5, "1号线|Line 1", 0xE4002B, 28, List.of("trunk", "east"));
        final RailRouteColors.RouteUse branch = new RailRouteColors.RouteUse(6, "1号线支线|Line 1 Branch", 0xF28C9B, 32, List.of("trunk", "branch"));
        final Map<String, Integer> lineColors = RailRouteColors.assign(List.of(branch, line));
        check(lineColors.get("trunk") == 0xE4002B, "a trunk shared with a branch service keeps the line's own colour");
        check(lineColors.get("branch") == 0xF28C9B, "the branch keeps the branch colour");

        final RailRouteColors.RouteUse twin = new RailRouteColors.RouteUse(0, "外环普通|Outer Local", 0x0000FF, 8, List.of("main"));
        check(RailRouteColors.assign(List.of(local, twin)).get("main") == 0x0000FF, "full ties go to the smaller route id");
        check(RailRouteColors.assign(List.of(local, twin)).equals(RailRouteColors.assign(List.of(twin, local))), "order of input does not matter");
        check(RailRouteColors.assign(List.of()).isEmpty(), "no routes, no colours");
        System.out.println("RailRouteColorsTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
