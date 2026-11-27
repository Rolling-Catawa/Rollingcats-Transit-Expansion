package cn.jstxjf_.rte.render;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.KeyMappings;
import cn.jstxjf_.rte.network.PacketConsistControl;
import cn.jstxjf_.rte.physics.TrainDynamics;
import cn.jstxjf_.rte.render.console.DriverConsoleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class FreeConsistDriving {

    private static final double CAB_LENGTH = 4.5;
    private static final double FLOOR = 1.0;
    private static final double WALL_MARGIN = 0.35;
    private static final double FRONT_MARGIN = 0.6;
    private static final double DEFAULT_WIDTH = 3;
    private static final double START_DEPTH = 1.6;

    private static volatile long drivingId;
    private static int cabEnd = 1;
    private static int notch;
    private static Frame lastFrame;

    private FreeConsistDriving() {
    }

    public static void setDriving(long id, int end) {
        drivingId = id;
        cabEnd = end < 0 ? -1 : 1;
        notch = -TrainDynamics.MAX_BRAKE_NOTCH;
        lastFrame = null;
        if (id == 0 && Minecraft.getInstance().screen instanceof DriverConsoleScreen) {
            Minecraft.getInstance().setScreen(null);
        }
    }

    public static long drivingId() {
        return drivingId;
    }

    public static int notch() {
        return notch;
    }

    public static void setNotch(int value) {
        final long id = drivingId;
        final int clamped = Math.max(TrainDynamics.EMERGENCY, Math.min(TrainDynamics.MAX_POWER_NOTCH, value));
        if (id == 0 || clamped == notch) {
            return;
        }
        notch = clamped;
        send(PacketConsistControl.NOTCH, id, notch);
    }

    public static void branch(int step) {
        final long id = drivingId;
        if (id != 0) {
            send(PacketConsistControl.BRANCH, id, step);
        }
    }

    public static boolean toggleReverser() {
        final long id = drivingId;
        if (id == 0) {
            return false;
        }
        send(PacketConsistControl.REVERSER, id, 0);
        return true;
    }

    public static void leave() {
        final long id = drivingId;
        if (id == 0) {
            return;
        }
        send(PacketConsistControl.LEAVE, id, 0);
        setDriving(0, 1);
    }

    public static void tick() {
        final Minecraft minecraft = Minecraft.getInstance();
        if (drivingId == 0 || minecraft.player == null) {
            return;
        }
        while (KeyMappings.NOTCH_UP.consumeClick()) {
            setNotch(notch + 1);
        }
        while (KeyMappings.NOTCH_DOWN.consumeClick()) {
            setNotch(notch - 1);
        }
        while (KeyMappings.BRANCH_LEFT.consumeClick()) {
            branch(-1);
        }
        while (KeyMappings.BRANCH_RIGHT.consumeClick()) {
            branch(1);
        }
        while (KeyMappings.DRIVER_CONSOLE.consumeClick()) {
            minecraft.setScreen(new DriverConsoleScreen());
        }
    }

    public static void frame() {
        final long id = drivingId;
        final LocalPlayer player = Minecraft.getInstance().player;
        if (id == 0 || player == null) {
            return;
        }
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        if (view == null) {
            return;
        }
        final Frame frame = cabFrame(view);
        if (frame == null) {
            return;
        }
        final Frame previous = lastFrame;
        lastFrame = frame;
        if (previous == null) {
            board(player, frame);
            return;
        }
        final double dx = player.getX() - previous.x;
        final double dz = player.getZ() - previous.z;
        final double depth = dx * previous.ux + dz * previous.uz;
        final double side = -dx * previous.uz + dz * previous.ux;
        final double halfWidth = frame.width / 2 - WALL_MARGIN;
        if (depth > CAB_LENGTH || Math.abs(side) > halfWidth + 1.5 || Math.abs(player.getY() - (previous.y + FLOOR)) > 2.5) {
            leave();
            return;
        }
        final double clampedDepth = Math.max(FRONT_MARGIN, depth);
        final double clampedSide = Math.max(-halfWidth, Math.min(halfWidth, side));
        final double x = frame.x + frame.ux * clampedDepth - frame.uz * clampedSide;
        final double z = frame.z + frame.uz * clampedDepth + frame.ux * clampedSide;
        final double y = frame.y + FLOOR;
        final double shiftX = x - player.getX();
        final double shiftZ = z - player.getZ();
        player.setPos(x, y, z);
        player.xo += shiftX;
        player.xOld += shiftX;
        player.zo += shiftZ;
        player.zOld += shiftZ;
        player.yo = y;
        player.yOld = y;
        final float turn = (float) Math.toDegrees(Math.atan2(frame.uz, frame.ux) - Math.atan2(previous.uz, previous.ux));
        final float wrapped = ((turn + 540F) % 360F) - 180F;
        player.setYRot(player.getYRot() + wrapped);
        player.yRotO += wrapped;
        final Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, 0, motion.z);
        player.setOnGround(true);
        player.fallDistance = 0;
    }

    private static void board(LocalPlayer player, Frame frame) {
        final double x = frame.x + frame.ux * START_DEPTH;
        final double z = frame.z + frame.uz * START_DEPTH;
        final double y = frame.y + FLOOR;
        player.setPos(x, y, z);
        player.xo = x;
        player.xOld = x;
        player.yo = y;
        player.yOld = y;
        player.zo = z;
        player.zOld = z;
        final float yaw = (float) Math.toDegrees(Math.atan2(frame.ux, -frame.uz));
        player.setYRot(yaw);
        player.yRotO = yaw;
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }

    public static DriverDashboard.State state(String hints) {
        final long id = drivingId;
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        if (view == null) {
            return new DriverDashboard.State(I18n.get("gui.rte.consist.hud.lost", id), 0, Double.NaN, Double.NaN, Double.NaN, -1, 0,
                notch, 0, List.of(), -1, -1, hints);
        }
        return new DriverDashboard.State(I18n.get("gui.rte.dashboard.consist", id), view.speed() * 3.6, view.limitKph(), Double.NaN, Double.NaN, -1, view.limitKph(),
            notch, view.direction() * cabEnd, view.branches(), view.selected(), view.junctionDistance(), hints);
    }

    public static void renderHud(GuiGraphics graphics) {
        if (drivingId == 0 || Minecraft.getInstance().screen instanceof DriverConsoleScreen) {
            return;
        }
        DriverDashboard.render(graphics, state(I18n.get("gui.rte.consist.hud.keys")));
    }

    private static Frame cabFrame(FreeConsistClient.View view) {
        final int index = cabEnd > 0 ? 0 : view.cars() - 1;
        final double[] car = FreeConsistClient.carPoints(view.id(), index);
        if (car == null) {
            return null;
        }
        final boolean front = cabEnd > 0;
        final double ox = front ? car[0] : car[3];
        final double oy = front ? car[1] : car[4];
        final double oz = front ? car[2] : car[5];
        final double tx = front ? car[3] : car[0];
        final double tz = front ? car[5] : car[2];
        final double length = Math.hypot(tx - ox, tz - oz);
        if (length < 1e-6) {
            return null;
        }
        final FreeConsistClient.Definition definition = FreeConsistClient.definition(view.id(), index);
        final double width = definition == null || !(definition.width() > 0) ? DEFAULT_WIDTH : definition.width();
        return new Frame(ox, oy, oz, (tx - ox) / length, (tz - oz) / length, width);
    }

    private static void send(int mode, long id, int value) {
        cn.jstxjf_.rte.bridge.network.RteClientNetwork.sendToServer(new PacketConsistControl(mode, id, value));
    }

    private record Frame(double x, double y, double z, double ux, double uz, double width) {
    }
}
