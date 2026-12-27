package cn.jstxjf_.rte.dev;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.consist.ConsistWorld;
import cn.jstxjf_.rte.consist.TrackLocation;
import cn.jstxjf_.rte.data.FreeConsistService;
import cn.jstxjf_.rte.physics.HandleState;
import net.minecraft.server.level.ServerLevel;
import org.mtr.mapping.registry.CommandBuilder;

import java.util.List;

/** Runs only in the development source set, on an explicitly isolated test server. */
final class ReleaseProbe {
    private ReleaseProbe() {
    }

    static int run(CommandBuilder.ContextHandler command, boolean check) {
        if (!Boolean.getBoolean("rte.releaseProbe") || !(command.getWorld().data instanceof ServerLevel level)) {
            return 0;
        }
        FreeConsistService.edit(level, context -> {
            try {
                final ConsistWorld world = context.world();
                final var simulator = cn.jstxjf_.rte.bridge.MtrBridge.simulator(level);
                if (check) {
                    verify(world.consists().size() == 2, "expected two saved trainsets");
                    verify(world.consists().stream().allMatch(c -> c.cars().size() == 2), "saved 2+2 composition");
                    verify(world.consists().stream().flatMap(c -> c.cars().stream()).allMatch(c -> c.type().startsWith("rte-probe-")), "saved vehicle definitions");
                    verify(world.consists().stream().flatMap(c -> c.cars().stream()).anyMatch(c -> c.parts().getOrDefault("headlight", 0.0) == 1), "saved individual part state");
                    for (final var consist : world.consists()) for (final var car : consist.cars()) {
                        final var siding = simulator.sidingIdMap.get(car.sidingId());
                        verify(siding != null, "saved siding definition");
                        verifyDefinition(siding.getVehicleCars().get(car.carIndex()));
                    }
                    RTE.LOGGER.info("[ReleaseProbe] PASS saved 2+2 and car parts");
                    return;
                }
                verify(world.consists().isEmpty(), "test requires empty free-consist world");
                final var graph = context.graph();
                final String segment = simulator.rails.stream().map(r -> r.getHexId()).filter(id -> graph.contains(id) && graph.length(id) >= 150 && Math.abs(graph.grade(id, 75, true)) < 0.001 && graph.radius(id, 75) > 100).findFirst().orElseThrow();
                final var siding = simulator.sidings.stream().filter(s -> s.getVehicleCars().size() >= 4).findFirst().orElseThrow();
                final var definitions = siding.getVehicleCars();
                for (int i = 0; i < 4; i++) verifyDefinition(definitions.get(i));
                final var first = world.add(List.of(car("a", siding.getId(), 0, definitions.get(0)), car("b", siding.getId(), 1, definitions.get(1))), new TrackLocation(segment, 79.8, true), 0.8);
                world.add(List.of(car("c", siding.getId(), 2, definitions.get(2)), car("d", siding.getId(), 3, definitions.get(3))), new TrackLocation(segment, 80 + definitions.get(2).getLength() + definitions.get(3).getLength(), true), 0);
                for (int i = 0; i < 100 && world.consists().size() > 1; i++) world.step(0.05);
                verify(world.consists().size() == 1 && first.cars().size() == 4, "live graph 2+2 coupling");
                first.cars().get(0).parts().put("headlight", 1.0);
                final var split = world.uncouple(first.id(), 2);
                verify(split != null && first.cars().size() == 2 && split.cars().size() == 2, "live graph split");
                first.setDirection(0);
                split.setDirection(0);
                first.setHandle(HandleState.fromLegacy(0, first.traits().emergencyBrake(), first.traits().serviceBrake(), first.traits().emergencyBrake()));
                split.setHandle(HandleState.fromLegacy(0, split.traits().emergencyBrake(), split.traits().serviceBrake(), split.traits().emergencyBrake()));
                for (int i = 0; i < 120; i++) world.step(0.05);
                verify(world.consists().size() == 2, "split remains separate");
                RTE.LOGGER.info("[ReleaseProbe] PASS live graph coupling, split, parts; saving 2+2");
            } catch (Exception | AssertionError error) {
                RTE.LOGGER.error("[ReleaseProbe] FAIL", error);
            }
        });
        return 1;
    }

    private static ConsistWorld.Car car(String id, long siding, int index, org.mtr.core.data.VehicleCar definition) {
        return new ConsistWorld.Car("rte-probe-" + id, definition.getLength(), 30000, true, siding, index);
    }

    private static void verifyDefinition(org.mtr.core.data.VehicleCar definition) {
        final var accessor = (cn.jstxjf_.rte.mixin.VehicleCarAccessor) (Object) definition;
        verify(Double.isFinite(accessor.rte$getCouplingPadding1()) && Double.isFinite(accessor.rte$getCouplingPadding2()), "real vehicle definition pads");
    }

    private static void verify(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
