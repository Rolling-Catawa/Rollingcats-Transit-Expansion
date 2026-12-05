package cn.jstxjf_.rte.render;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
//$$ import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.data.ManualDrivingPhysics;
import cn.jstxjf_.rte.data.ReverserStore;
import cn.jstxjf_.rte.data.TrainPhysicsStore;
import cn.jstxjf_.rte.mixin.VehicleAccessor;
import cn.jstxjf_.rte.mixin.VehicleRidingMovementAccessor;
import cn.jstxjf_.rte.physics.AtpSupervisor;
import cn.jstxjf_.rte.physics.DashboardModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.data.VehicleExtension;

import java.util.List;

public final class MtrDriverHud {

    private static final int MTR_FULL_NOTCH = 7;

    private MtrDriverHud() {
    }

    public static void render(GuiGraphics graphics) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !TrainPhysicsStore.enabled() || FreeConsistDriving.drivingId() != 0) {
            return;
        }
        final long ridingId = VehicleRidingMovementAccessor.rte$getRidingVehicleId();
        if (ridingId == 0) {
            return;
        }
        VehicleExtension vehicle = null;
        for (final VehicleExtension candidate : MinecraftClientData.getInstance().vehicles) {
            if (candidate.getId() == ridingId) {
                vehicle = candidate;
                break;
            }
        }
        if (vehicle == null || !vehicle.vehicleExtraData.getIsCurrentlyManual() || !isDriver(vehicle, minecraft)) {
            return;
        }
        final VehicleAccessor accessor = (VehicleAccessor) (Object) vehicle;
        final double speed = accessor.getSpeed() * 1000;
        final AtpSupervisor.Result atp = ManualDrivingPhysics.supervise(vehicle.vehicleExtraData, speed, accessor.getRailProgress(),
            ManualDrivingPhysics.resolve(vehicle.vehicleExtraData).serviceBrake());
        final int fullNotch = MTR_FULL_NOTCH * Math.max(1, cn.jstxjf_.rte.RTEConfig.manualNotchMultiplier);
        final int notch = DashboardModel.notchFromMtr(vehicle.vehicleExtraData.getPowerLevel(), fullNotch);
        final int reverser = ReverserStore.get(vehicle.getId()).tractionDirection();
        final String route = vehicle.vehicleExtraData.getThisRouteName();
        final String title = route == null || route.isEmpty() ? I18n.get("gui.rte.dashboard.train") : route.split("\\|")[0];
        DriverDashboard.render(graphics, new DriverDashboard.State(title, speed * 3.6, atp.permitted() * 3.6,
            Double.isFinite(atp.targetDistance()) ? atp.targetSpeed() * 3.6 : Double.NaN, atp.targetDistance(), atp.level().ordinal(),
            vehicle.vehicleExtraData.getMaxManualSpeed() * 3600, notch, reverser, List.of(), -1, -1, I18n.get("gui.rte.dashboard.train_keys"), extras(vehicle)));
    }

    private static DriverDashboard.Extras extras(VehicleExtension vehicle) {
        final int cars = vehicle.vehicleExtraData.immutableVehicleCars.size();
        final boolean open = vehicle.persistentVehicleData.getDoorValue() > 0;
        final boolean[] doors = new boolean[cars];
        final boolean[] pantograph = new boolean[cars];
        java.util.Arrays.fill(doors, open);
        java.util.Arrays.fill(pantograph, true);
        return new DriverDashboard.Extras(cars, new boolean[cars], doors, doors, pantograph, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN,
            null, Double.NaN, Double.NaN, Double.NaN, true);
    }

    private static boolean isDriver(VehicleExtension vehicle, Minecraft minecraft) {
        final boolean[] driver = {false};
        vehicle.vehicleExtraData.iterateRidingEntities(entity -> {
            if (entity.uuid.equals(minecraft.player.getUUID()) && entity.isDriver()) {
                driver[0] = true;
            }
        });
        return driver[0];
    }
}
