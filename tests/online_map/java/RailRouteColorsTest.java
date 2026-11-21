import cn.jstxjf_.rte.web.core.RailRouteColors;

import java.util.List;
import java.util.Map;

public class RailRouteColorsTest {

    public static void main(String[] args) {
        final RailRouteColors.RouteUse local = new RailRouteColors.RouteUse(2, 0x00FF00, 8, List.of("main", "loop", "shared"));
        final RailRouteColors.RouteUse express = new RailRouteColors.RouteUse(1, 0xFF0000, 4, List.of("main", "shared", "bypass"));
        final Map<String, Integer> colors = RailRouteColors.assign(List.of(express, local));
        check(colors.get("loop") == 0x00FF00 && colors.get("bypass") == 0xFF0000, "rails used by one route take its colour");
        check(colors.get("main") == 0x00FF00 && colors.get("shared") == 0x00FF00, "shared rails take the colour of the route with more stops");
        final RailRouteColors.RouteUse twin = new RailRouteColors.RouteUse(0, 0x0000FF, 8, List.of("main"));
        check(RailRouteColors.assign(List.of(local, twin)).get("main") == 0x0000FF, "ties go to the smaller route id");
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
