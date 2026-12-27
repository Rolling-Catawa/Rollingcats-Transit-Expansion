package cn.jstxjf_.rte.dev;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.data.ManualDrivingPhysics;
import org.mtr.core.data.PathData;
import org.mtr.core.data.Siding;
import org.mtr.core.data.Vehicle;
import org.mtr.core.simulation.Simulator;

import java.util.ArrayList;
import java.util.List;

final class PhysicsProbe {

    private static final double STEP = 100;

    private PhysicsProbe() {
    }

    static String run(Simulator simulator) {
        int vehicles = 0;
        int total = 0;
        int onRoute = 0;
        double longest = 0;
        final java.util.Set<String> routes = new java.util.HashSet<>();
        double steepest = 0;
        double tightest = Double.POSITIVE_INFINITY;
        for (final Siding siding : new ArrayList<>(simulator.sidings)) {
            for (final Vehicle vehicle : new ArrayList<>(cn.jstxjf_.rte.compat.SidingCompat.vehicles(siding))) {
                final List<PathData> path = vehicle.vehicleExtraData.immutablePath;
                total++;
                onRoute += vehicle.getIsOnRoute() ? 1 : 0;
                longest = Math.max(longest, path.size() < 2 ? 0 : path.get(path.size() - 2).getEndDistance());
                if (path.size() < 3 || vehicles >= 40 || !vehicle.getIsOnRoute() || !routes.add(String.valueOf(vehicle.vehicleExtraData.getThisRouteName()))) {
                    continue;
                }
                vehicles++;
                final double end = Math.min(path.get(path.size() - 2).getEndDistance(), path.get(0).getStartDistance() + 20000);
                double routeGrade = 0;
                double routeRadius = Double.POSITIVE_INFINITY;
                final double start = path.get(0).getStartDistance();
                final double step = Math.max(STEP, (end - start) / 120);
                for (double d = start; d < end; d += step) {
                    final double[] geometry = ManualDrivingPhysics.geometry(path, simulator, d);
                    steepest = Math.max(steepest, Math.abs(geometry[0]));
                    tightest = Math.min(tightest, geometry[1]);
                    routeGrade = Math.abs(geometry[0]) > Math.abs(routeGrade) ? geometry[0] : routeGrade;
                    routeRadius = Math.min(routeRadius, geometry[1]);
                }
                RTE.LOGGER.info("[PhysicsProbe] route {} steepest {} tightest {}", vehicle.vehicleExtraData.getThisRouteName(), String.format("%+.4f", routeGrade), String.format("%.0f", routeRadius));
            }
        }
        return String.format("physics probe: %d trains of %d (%d on route, longest path %.0f), steepest grade %.3f, tightest radius %.0f", vehicles, total, onRoute, longest, steepest, tightest);
    }
}
