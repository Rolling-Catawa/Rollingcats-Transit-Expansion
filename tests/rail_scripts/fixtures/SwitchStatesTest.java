import cn.jstxjf_.rte.consist.SwitchStates;
import cn.jstxjf_.rte.consist.SwitchStates.Approach;
import cn.jstxjf_.rte.consist.SwitchStates.Branch;
import cn.jstxjf_.rte.consist.SwitchStates.Candidate;
import cn.jstxjf_.rte.consist.TrackGraph;

import java.util.List;

public class SwitchStatesTest {

    public static void main(String[] args) {
        final double[] east = {1, 0};
        final List<Candidate> candidates = List.of(
            new Candidate(new TrackGraph.Link("right", true), heading(-12)),
            new Candidate(new TrackGraph.Link("back", true), heading(170)),
            new Candidate(new TrackGraph.Link("main", true), heading(0)),
            new Candidate(new TrackGraph.Link("left", true), heading(10)));
        final List<Branch> branches = SwitchStates.branches(east, candidates);
        check(branches.size() == 3, "a branch that would need the train to reverse is not a way through");
        check(branches.get(0).link().segment().equals("left") && branches.get(1).link().segment().equals("main") && branches.get(2).link().segment().equals("right"), "branches are listed from left to right");
        check(branches.get(0).side() == SwitchStates.Side.LEFT && branches.get(1).side() == SwitchStates.Side.STRAIGHT && branches.get(2).side() == SwitchStates.Side.RIGHT, "each branch is labelled left, straight or right");

        final SwitchStates states = new SwitchStates();
        final Approach approach = new Approach("in", true);
        check(states.select(approach, branches).link().segment().equals("main"), "a switch nobody has thrown leads straight on");
        check(states.set(approach, "left", branches, false), "a free switch can be thrown");
        check(states.select(approach, branches).link().segment().equals("left"), "a thrown switch leads to the chosen branch");
        check(!states.set(approach, "right", branches, true), "a switch with a train on it cannot be thrown");
        check(states.select(approach, branches).link().segment().equals("left"), "a refused throw changes nothing");
        check(!states.set(approach, "back", branches, false), "a switch cannot be set to a branch it does not lead to");

        check(states.cycle(approach, branches, false).equals("main"), "cycling moves one branch to the right");
        check(states.cycle(approach, branches, false).equals("right"), "cycling continues to the right");
        check(states.cycle(approach, branches, false).equals("left"), "cycling wraps around to the leftmost branch");
        check(states.cycle(approach, branches, true) == null, "an occupied switch does not cycle");

        final List<Branch> rebuilt = SwitchStates.branches(east, List.of(candidates.get(2), candidates.get(0)));
        check(states.select(approach, rebuilt).link().segment().equals("main"), "a switch set to a branch that was removed falls back to straight on");

        final SwitchStates copy = SwitchStates.fromJson(states.toJson());
        check(copy.select(approach, branches).link().segment().equals("left"), "switch positions survive a round trip through JSON");
        check(SwitchStates.fromJson("broken").select(approach, branches).link().segment().equals("main"), "damaged switch data reads as all straight on");

        check(SwitchStates.branches(east, List.of(candidates.get(2))).size() == 1, "a single way on is not a choice");
        System.out.println("SwitchStatesTest passed");
    }

    private static double[] heading(double degreesLeft) {
        final double radians = Math.toRadians(degreesLeft);
        return new double[]{Math.cos(radians), -Math.sin(radians)};
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
