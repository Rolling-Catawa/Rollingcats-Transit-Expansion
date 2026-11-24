package cn.jstxjf_.rte.render;

import cn.jstxjf_.rte.data.ManualDrivingPhysics;
import cn.jstxjf_.rte.data.TrainPhysicsStore;
import cn.jstxjf_.rte.mixin.VehicleAccessor;
import cn.jstxjf_.rte.physics.AtpSupervisor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mod.data.VehicleExtension;

import java.util.Locale;

public final class AtpDisplay {

    private static final int FULL_BRIGHT = 0xF000F0;
    private static final int WIDTH = 150;
    private static final int LINE = 10;
    private static final int[] LEVEL_COLORS = {0xFF55FF55, 0xFFFFFF55, 0xFFFFAA00, 0xFFFF5555};

    private AtpDisplay() {
    }

    public static void draw(GraphicsHolder holder, VehicleExtension vehicle) {
        if (vehicle == null || !TrainPhysicsStore.enabled() || !vehicle.vehicleExtraData.getIsCurrentlyManual()) {
            return;
        }
        final VehicleAccessor accessor = (VehicleAccessor) (Object) vehicle;
        final double speed = accessor.getSpeed() * 1000;
        final AtpSupervisor.Result result = ManualDrivingPhysics.supervise(vehicle.vehicleExtraData, speed,
            accessor.getRailProgress(), ManualDrivingPhysics.resolve(vehicle.vehicleExtraData).serviceBrake());
        final Minecraft minecraft = Minecraft.getInstance();
        final int x = minecraft.getWindow().getGuiScaledWidth() - WIDTH;
        final int y = minecraft.getWindow().getGuiScaledHeight() - LINE * 5;
        final int color = LEVEL_COLORS[result.level().ordinal()];
        final cn.jstxjf_.rte.physics.Reverser reverser = cn.jstxjf_.rte.data.ReverserStore.get(vehicle.getId());
        holder.drawText(I18n.get("gui.rte.reverser.hud", I18n.get("gui.rte.reverser.short." + reverser.name().toLowerCase(Locale.ROOT))), x, y - LINE, reverser == cn.jstxjf_.rte.physics.Reverser.FORWARD ? 0xFFFFFFFF : 0xFFFFAA00, true, FULL_BRIGHT);
        holder.drawText(I18n.get("gui.rte.atp.state." + result.level().name().toLowerCase(Locale.ROOT)), x, y, color, true, FULL_BRIGHT);
        holder.drawText(I18n.get("gui.rte.atp.speed", kph(speed), kph(result.permitted())), x, y + LINE, 0xFFFFFFFF, true, FULL_BRIGHT);
        if (Double.isFinite(result.targetDistance())) {
            holder.drawText(I18n.get("gui.rte.atp.target", kph(result.targetSpeed()), Math.round(Math.max(0, result.targetDistance()))), x, y + LINE * 2, 0xFFAACCFF, true, FULL_BRIGHT);
        } else {
            holder.drawText(I18n.get("gui.rte.atp.no_target"), x, y + LINE * 2, 0xFFAACCFF, true, FULL_BRIGHT);
        }
    }

    private static String kph(double metresPerSecond) {
        return Double.isFinite(metresPerSecond) ? Long.toString(Math.round(metresPerSecond * 3.6)) : "--";
    }
}
