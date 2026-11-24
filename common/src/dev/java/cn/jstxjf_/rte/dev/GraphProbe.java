package cn.jstxjf_.rte.dev;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.consist.ConsistWorld;
import cn.jstxjf_.rte.consist.MtrTrackGraph;
import cn.jstxjf_.rte.consist.SwitchStates;
import cn.jstxjf_.rte.consist.TrackLocation;
import org.mtr.core.data.Position;
import org.mtr.core.data.Rail;
import org.mtr.core.simulation.Simulator;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class GraphProbe {

    private GraphProbe() {
    }

    static String run(Simulator simulator) {
        final MtrTrackGraph graph = MtrTrackGraph.build(simulator, new SwitchStates());
        int choices = 0;
        final Map<SwitchStates.Side, Integer> sides = new EnumMap<>(SwitchStates.Side.class);
        final Set<Position> junctions = new HashSet<>();
        for (final Rail rail : new ArrayList<>(simulator.rails)) {
            final String id = rail.getHexId();
            if (!graph.contains(id)) {
                continue;
            }
            for (final boolean atEnd : new boolean[]{false, true}) {
                final List<SwitchStates.Branch> branches = graph.branches(new SwitchStates.Approach(id, atEnd));
                if (branches.size() > 1) {
                    choices++;
                    junctions.add(graph.node(id, atEnd));
                    for (final SwitchStates.Branch branch : branches) {
                        sides.merge(branch.side(), 1, Integer::sum);
                    }
                }
            }
        }
        String rolled = "no slope found";
        for (final Rail rail : new ArrayList<>(simulator.rails)) {
            final String id = rail.getHexId();
            if (!graph.contains(id) || graph.length(id) < 50) {
                continue;
            }
            final double grade = graph.grade(id, graph.length(id) / 2, true);
            if (Math.abs(grade) < 0.02) {
                continue;
            }
            final ConsistWorld world = new ConsistWorld(graph);
            final ConsistWorld.FreeConsist wagon = world.add(List.of(new ConsistWorld.Car("probe", 20, 30000, false)),
                new TrackLocation(id, graph.length(id) / 2, grade < 0), 0);
            final Set<String> visited = new HashSet<>();
            double maxSpeed = 0;
            for (int i = 0; i < 3600; i++) {
                world.step(0.05);
                visited.add(wagon.front().segment());
                maxSpeed = Math.max(maxSpeed, Math.abs(wagon.speed()));
            }
            final org.mtr.core.tool.Vector where = graph.position(id, graph.length(id) / 2);
            rolled = String.format("wagon placed on %.1f%% grade at %d %d %d visited %d segments, top speed %.0f km/h, final speed %.1f km/h",
                Math.abs(grade) * 100, Math.round(where.x()), Math.round(where.y()), Math.round(where.z()), visited.size(), maxSpeed * 3.6, wagon.speed() * 3.6);
            break;
        }
        final String summary = String.format("graph probe: %d rails, %d junction nodes, %d facing approaches, branches %s; %s",
            simulator.rails.size(), junctions.size(), choices, sides, rolled);
        RTE.LOGGER.info("[GraphProbe] {}", summary);
        return summary;
    }
}
