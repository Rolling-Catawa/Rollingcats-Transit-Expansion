package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.physics.HandleState;
import cn.jstxjf_.rte.consist.ConsistWorld;
import cn.jstxjf_.rte.consist.MtrTrackGraph;
import cn.jstxjf_.rte.consist.TrackLocation;
import cn.jstxjf_.rte.physics.TrainPhysicsProfile;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.mtr.core.data.Siding;
import org.mtr.core.data.VehicleCar;
import org.mtr.core.simulation.Simulator;

import java.util.ArrayList;
import java.util.List;

public final class FreeConsistSpawner {

    public static final double PLACE_RANGE = 8;

    private FreeConsistSpawner() {
    }

    public static Siding siding(ServerLevel level, long sidingId) {
        final Simulator simulator;
        try {
            simulator = cn.jstxjf_.rte.bridge.MtrBridge.simulator(level);
        } catch (Exception e) {
            return null;
        }
        if (simulator == null) {
            return null;
        }
        for (final Siding siding : new ArrayList<>(simulator.sidings)) {
            if (siding.getId() == sidingId) {
                return siding;
            }
        }
        return null;
    }

    public static boolean spawn(ServerPlayer player, ServerLevel level, Siding siding, double x, double y, double z) {
        final List<VehicleCar> vehicleCars = new ArrayList<>(siding.getVehicleCars());
        if (vehicleCars.isEmpty()) {
            tell(player, "commands.rte.consist.no_cars", TrainPhysicsCommand.label(siding));
            return false;
        }
        double totalLength = 0;
        for (final VehicleCar car : vehicleCars) {
            totalLength += car.getLength();
        }
        final TrainPhysicsProfile.Resolved resolved = TrainPhysicsStore.get(siding.getId()).resolve(vehicleCars.size(), totalLength,
            siding.getAcceleration() * 1e6, siding.getDeceleration() * 1e6, siding.getMaxManualSpeed() * 1000);
        final int powered = resolved.consist().poweredCars();
        final List<ConsistWorld.Car> cars = new ArrayList<>();
        for (int i = 0; i < vehicleCars.size(); i++) {
            final boolean isPowered = (i + 1) * powered / vehicleCars.size() > i * powered / vehicleCars.size();
            cars.add(new ConsistWorld.Car(vehicleCars.get(i).getVehicleId(), vehicleCars.get(i).getLength(), resolved.consist().carMass(), isPowered, siding.getId(), i));
        }
        final ConsistWorld.Traits traits = new ConsistWorld.Traits(resolved.consist().tractionPerPoweredCar(), resolved.consist().powerPerPoweredCar(),
            resolved.serviceBrake(), resolved.emergencyBrake());
        final double lookX = player.getLookAngle().x;
        final double lookZ = player.getLookAngle().z;
        FreeConsistService.edit(level, context -> {
            final MtrTrackGraph graph = context.graph();
            final TrackLocation nearest = graph.nearest(x, y, z, PLACE_RANGE);
            if (nearest == null) {
                tell(player, "commands.rte.consist.no_rail");
                return;
            }
            final double[] heading = graph.heading(nearest.segment(), nearest.offset(), true);
            final TrackLocation front = heading[0] * lookX + heading[1] * lookZ >= 0 ? nearest : nearest.reversed();
            final ConsistWorld.FreeConsist consist = context.world().add(cars, front, 0, traits);
            consist.setHandle(new HandleState(false, 0, 1, false));
            consist.setCylinder(1);
            tell(player, "commands.rte.consist.spawned", consist.id(), cars.size());
        });
        return true;
    }

    private static void tell(ServerPlayer player, String key, Object... arguments) {
        player.getServer().execute(() -> player.displayClientMessage(Component.translatable(key, arguments), false));
    }
}
