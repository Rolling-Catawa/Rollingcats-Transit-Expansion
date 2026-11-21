import cn.jstxjf_.rte.web.core.CrossingInterlock;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class CrossingInterlockTest {

    public static void main(String[] args) {
        final CrossingInterlock interlock = new CrossingInterlock();
        interlock.setCrossings(Map.of("ew", Set.of("ns"), "ns", Set.of("ew")));
        check(interlock.tryEnter(1, "plain", List.of(), 0), "rails without crossings are always free");
        check(interlock.tryEnter(1, "ew", List.of(), 0), "the first train takes the crossing");
        check(!interlock.tryEnter(2, "ns", List.of(), 10), "a train on the crossing line has to wait");
        check(interlock.tryEnter(1, "ew", List.of(), 20), "the holding train may keep asking");
        check(interlock.tryEnter(3, "ew", List.of(), 20), "trains on the same rail are left to normal signalling");

        interlock.refresh(Map.of(1L, moving(Set.of(), Set.of("ew")), 3L, stopped(Set.of(), Set.of())), 1000);
        check(!interlock.tryEnter(2, "ns", List.of(), 1000), "a moving train keeps the crossing it is heading for");
        interlock.refresh(Map.of(1L, stopped(Set.of(), Set.of("ew"))), 2000);
        check(interlock.tryEnter(2, "ns", List.of(), 2000), "a train that stopped before the crossing gives it up");

        final CrossingInterlock onCrossing = new CrossingInterlock();
        onCrossing.setCrossings(Map.of("ew", Set.of("ns"), "ns", Set.of("ew")));
        check(onCrossing.tryEnter(1, "ew", List.of(), 0), "first train reserves");
        onCrossing.refresh(Map.of(1L, stopped(Set.of("ew"), Set.of())), 1000);
        check(!onCrossing.tryEnter(2, "ns", List.of(), 1000), "a train standing on the crossing keeps it");
        onCrossing.refresh(Map.of(1L, moving(Set.of("after"), Set.of())), 2000);
        check(onCrossing.tryEnter(2, "ns", List.of(), 2000), "the crossing is released once the train has left it");

        final CrossingInterlock box = new CrossingInterlock();
        box.setCrossings(Map.of("ew", Set.of("ns"), "ns", Set.of("ew")));
        box.refresh(Map.of(3L, stopped(Set.of("exit"), Set.of())), 0);
        check(!box.tryEnter(2, "ns", List.of("exit"), 10), "no train enters a crossing whose exit is blocked");
        check(box.tryEnter(1, "ew", List.of(), 10), "a refused train holds nothing");
        check(box.tryEnter(3, "ew", List.of("exit"), 10), "a train's own position does not block its exit");

        final CrossingInterlock vanished = new CrossingInterlock();
        vanished.setCrossings(Map.of("ew", Set.of("ns"), "ns", Set.of("ew")));
        check(vanished.tryEnter(1, "ew", List.of(), 0), "reserve before vanishing");
        vanished.refresh(Map.of(), CrossingInterlock.GRACE_MS + 1);
        check(vanished.tryEnter(2, "ns", List.of(), CrossingInterlock.GRACE_MS + 2), "a train that vanished does not block the crossing forever");
        vanished.setCrossings(Map.of());
        check(vanished.tryEnter(1, "ew", List.of(), 0), "clearing the crossings frees everything");
        System.out.println("CrossingInterlockTest passed");
    }

    private static CrossingInterlock.Presence moving(Set<String> occupied, Set<String> ahead) {
        return new CrossingInterlock.Presence(occupied, ahead, true);
    }

    private static CrossingInterlock.Presence stopped(Set<String> occupied, Set<String> ahead) {
        return new CrossingInterlock.Presence(occupied, ahead, false);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
