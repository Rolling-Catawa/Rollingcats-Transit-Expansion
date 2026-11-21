import cn.jstxjf_.rte.web.core.YieldRules;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class YieldRulesTest {

    public static void main(String[] args) {
        final YieldRules.TrainPath local = new YieldRules.TrainPath(1, 0, true, "loop", List.of("merge", "main2"), Map.of(), List.of("main0"), List.of(), 0, 20);
        final YieldRules.TrainPath express = new YieldRules.TrainPath(2, 1, false, null, List.of(), upcoming("main0", 100.0, "through", 400.0, "merge", 720.0, "main2", 900.0), List.of(), List.of(), 0, 20);
        check(forOf(YieldRules.decide(List.of(local, express))).equals(Map.of(1L, 2L)), "local yields to an approaching express that can pass");
        check(YieldRules.decide(List.of(local, express)).get(1L).rail().equals("merge") && YieldRules.decide(List.of(local, express)).get(1L).distance() == 720.0, "decision records the merge rail");

        final YieldRules.TrainPath blockedExpress = new YieldRules.TrainPath(2, 1, false, null, List.of(), upcoming("main0", 100.0, "loop", 400.0, "merge", 720.0), List.of(), List.of(), 0, 20);
        check(YieldRules.decide(List.of(local, blockedExpress)).isEmpty(), "no yield when the express would pass through the same platform track");

        final YieldRules.TrainPath farExpress = new YieldRules.TrainPath(2, 1, false, null, List.of(), upcoming("merge", YieldRules.HORIZON + 1), List.of(), List.of(), 0, 20);
        check(YieldRules.decide(List.of(local, farExpress)).isEmpty(), "no yield when the express is beyond the horizon");

        final YieldRules.TrainPath passedExpress = new YieldRules.TrainPath(2, 1, false, null, List.of(), upcoming("main3", 50.0, "main4", 300.0), List.of(), List.of(), 0, 20);
        check(YieldRules.decide(List.of(local, passedExpress)).isEmpty(), "release once the express has passed the merge");

        final YieldRules.TrainPath equal = new YieldRules.TrainPath(2, 0, false, null, List.of(), upcoming("merge", 100.0), List.of(), List.of(), 0, 20);
        check(YieldRules.decide(List.of(local, equal)).isEmpty(), "equal priority does not yield");

        final YieldRules.TrainPath moving = new YieldRules.TrainPath(1, 0, false, "loop", List.of("merge"), Map.of(), List.of("main0"), List.of(), 0, 20);
        check(YieldRules.decide(List.of(moving, express)).isEmpty(), "trains between stations never yield");

        final YieldRules.TrainPath nearer = new YieldRules.TrainPath(3, 2, false, null, List.of(), upcoming("main0", 50.0, "merge", 300.0), List.of(), List.of(), 0, 20);
        check(forOf(YieldRules.decide(List.of(local, express, nearer))).equals(Map.of(1L, 3L)), "the nearest faster train is reported");
        final YieldRules.TrainPath aheadExpress = new YieldRules.TrainPath(2, 1, false, null, List.of(), upcoming("merge", 0.0, "main2", 150.0), List.of(), List.of(), 0, 20);
        check(YieldRules.decide(List.of(local, aheadExpress)).isEmpty(), "an express already on the departure tracks is ahead, not behind");
        final YieldRules.TrainPath stuckLocal = new YieldRules.TrainPath(4, 0, false, null, List.of(), upcoming("through", 0.0, "merge", 300.0), List.of(), List.of(), 0, 20);
        check(YieldRules.decide(List.of(local, express, stuckLocal)).isEmpty(), "no yield when another train stands between the express and the merge");
        final YieldRules.TrainPath clearAhead = new YieldRules.TrainPath(4, 0, false, null, List.of(), upcoming("elsewhere", 0.0), List.of(), List.of(), 0, 20);
        check(forOf(YieldRules.decide(List.of(local, express, clearAhead))).equals(Map.of(1L, 2L)), "unrelated trains do not prevent yielding");
        final YieldRules.TrainPath otherTrack = new YieldRules.TrainPath(5, 1, false, null, List.of(), upcoming("other", 100.0, "merge", 500.0), List.of("other0"), List.of(), 0, 20);
        check(YieldRules.decide(List.of(local, otherTrack)).isEmpty(), "no yield at a station without a passing track shared with the express");
        final YieldRules.TrainPath besideLocal = new YieldRules.TrainPath(5, 1, false, null, List.of(), upcoming("through", 0.0, "merge", 200.0), List.of("main0", "split"), List.of(), 0, 20);
        check(forOf(YieldRules.decide(List.of(local, besideLocal))).equals(Map.of(1L, 5L)), "an express already past the split still counts");
        final YieldRules.TrainPath followerOnTurnout = new YieldRules.TrainPath(6, 0, false, null, List.of(), upcoming("turnout", 0.0, "loop", 40.0), List.of("main0"), List.of("turnout", "main0"), 0, 20);
        check(YieldRules.decide(List.of(local, express, followerOnTurnout)).isEmpty(), "no yield when a following train's body fouls the express path");
        final YieldRules.TrainPath expressOnMain = new YieldRules.TrainPath(7, 1, false, null, List.of(), upcoming("main0", 0.0, "through", 300.0, "merge", 620.0), List.of(), List.of("main0"), 50, 20);
        final YieldRules.TrainPath tailOnSameRail = new YieldRules.TrainPath(8, 0, false, null, List.of(), upcoming("turnout", 0.0, "loop", 30.0), List.of("main0"), List.of("turnout", "main0"), 5, 20);
        check(YieldRules.decide(List.of(local, expressOnMain, tailOnSameRail)).isEmpty(), "a train ahead on the express's own rail blocks the overtake");
        final YieldRules.TrainPath behindOnSameRail = new YieldRules.TrainPath(8, 0, false, null, List.of(), upcoming("main0", 0.0), List.of("prev"), List.of("main0", "prev"), 10, 20);
        check(forOf(YieldRules.decide(List.of(local, expressOnMain, behindOnSameRail))).equals(Map.of(1L, 7L)), "a train behind the express on the same rail does not block");
        final YieldRules.TrainPath standingExpress = new YieldRules.TrainPath(2, 1, false, null, List.of(), upcoming("main0", 100.0, "through", 400.0, "merge", 720.0), List.of(), List.of(), 0, 0);
        check(YieldRules.decide(List.of(local, standingExpress)).isEmpty(), "no yield for an express that is standing still");
        final YieldRules.TrainPath trainOnDeparture = new YieldRules.TrainPath(9, 0, false, null, List.of(), upcoming("main2", 0.0), List.of("merge"), List.of("main2", "merge"), 5, 0);
        check(YieldRules.decide(List.of(local, express, trainOnDeparture)).isEmpty(), "no yield while another train stands on the departure tracks");
        final YieldRules.TrainPath distantExpress = new YieldRules.TrainPath(2, 1, false, null, List.of(), upcoming("main0", 100.0, "merge", 1600.0), List.of(), List.of(), 0, 20);
        check(YieldRules.decide(List.of(local, distantExpress)).isEmpty(), "no yield for an express more than 1.5 km from the merge");
        System.out.println("YieldRulesTest passed");
    }

    private static Map<Long, Long> forOf(Map<Long, YieldRules.Decision> decisions) {
        final Map<Long, Long> result = new java.util.HashMap<>();
        decisions.forEach((key, value) -> result.put(key, value.forTrain()));
        return result;
    }

    private static Map<String, Double> upcoming(Object... pairs) {
        final Map<String, Double> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], (Double) pairs[i + 1]);
        }
        return map;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
