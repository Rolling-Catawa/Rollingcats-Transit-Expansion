package cn.jstxjf_.rte.render;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.network.PacketConsistControl;
import cn.jstxjf_.rte.physics.TrainDynamics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class FreeConsistDriving {

    private static final double CAB_SETBACK = 1.5;
    private static final double EYE_LIFT = 1.2;

    private static volatile long drivingId;
    private static int notch;

    private FreeConsistDriving() {
    }

    public static void setDriving(long id) {
        drivingId = id;
        notch = TrainDynamics.EMERGENCY + 1;
    }

    public static long drivingId() {
        return drivingId;
    }

    public static void tick() {
        final long id = drivingId;
        final Minecraft minecraft = Minecraft.getInstance();
        final LocalPlayer player = minecraft.player;
        if (id == 0 || player == null) {
            return;
        }
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        if (view == null) {
            return;
        }
        final int previousNotch = notch;
        while (minecraft.options.keyUp.consumeClick()) {
            notch = Math.min(TrainDynamics.MAX_POWER_NOTCH, notch + 1);
        }
        while (minecraft.options.keyDown.consumeClick()) {
            notch = Math.max(TrainDynamics.EMERGENCY, notch - 1);
        }
        if (notch != previousNotch) {
            send(PacketConsistControl.NOTCH, id, notch);
        }
        while (minecraft.options.keyLeft.consumeClick()) {
            send(PacketConsistControl.BRANCH, id, -1);
        }
        while (minecraft.options.keyRight.consumeClick()) {
            send(PacketConsistControl.BRANCH, id, 1);
        }
        if (minecraft.options.keyShift.consumeClick()) {
            send(PacketConsistControl.LEAVE, id, 0);
            drivingId = 0;
            return;
        }
        follow(player, view);
    }

    public static void frame() {
        final long id = drivingId;
        final LocalPlayer player = Minecraft.getInstance().player;
        if (id == 0 || player == null) {
            return;
        }
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        if (view != null) {
            follow(player, view);
        }
    }

    private static void follow(LocalPlayer player, FreeConsistClient.View view) {
        final double[] cab = cab(view);
        if (cab == null) {
            return;
        }
        final double x = cab[0];
        final double y = cab[1] + EYE_LIFT;
        final double z = cab[2];
        player.setPos(x, y, z);
        player.xo = x;
        player.yo = y;
        player.zo = z;
        player.xOld = x;
        player.yOld = y;
        player.zOld = z;
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }

    public static boolean toggleReverser() {
        final long id = drivingId;
        if (id == 0) {
            return false;
        }
        send(PacketConsistControl.REVERSER, id, 0);
        return true;
    }

    public static void renderHud(GuiGraphics graphics) {
        final long id = drivingId;
        if (id == 0) {
            return;
        }
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        final String title = I18n.get("gui.rte.dashboard.consist", id);
        final String hints = I18n.get("gui.rte.consist.hud.keys");
        if (view == null) {
            DriverDashboard.render(graphics, new DriverDashboard.State(I18n.get("gui.rte.consist.hud.lost", id), 0, Double.NaN, Double.NaN, Double.NaN, -1, 0,
                notch, 1, List.of(), -1, -1, hints));
            return;
        }
        DriverDashboard.render(graphics, new DriverDashboard.State(title, view.speed() * 3.6, view.limitKph(), Double.NaN, Double.NaN, -1, view.limitKph(),
            notch, view.direction(), view.branches(), view.selected(), view.junctionDistance(), hints));
    }

    private static double[] cab(FreeConsistClient.View view) {
        final boolean fromFront = view.direction() >= 0;
        final double[] car = FreeConsistClient.carPoints(view.id(), fromFront ? 0 : view.cars() - 1);
        if (car == null) {
            return null;
        }
        final double sx = fromFront ? car[0] : car[3];
        final double sy = fromFront ? car[1] : car[4];
        final double sz = fromFront ? car[2] : car[5];
        final double tx = fromFront ? car[3] : car[0];
        final double tz = fromFront ? car[5] : car[2];
        final double length = Math.max(1e-6, Math.hypot(tx - sx, tz - sz));
        return new double[]{sx + (tx - sx) / length * CAB_SETBACK, sy, sz + (tz - sz) / length * CAB_SETBACK};
    }

    private static String notchLabel(int value) {
        if (value > 0) {
            return "P" + value;
        }
        if (value == 0) {
            return "N";
        }
        return value <= TrainDynamics.EMERGENCY ? "EB" : "B" + -value;
    }

    private static void send(int mode, long id, int value) {
        cn.jstxjf_.rte.bridge.network.RteClientNetwork.sendToServer(new PacketConsistControl(mode, id, value));
    }
}
