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
import net.minecraft.client.resources.language.I18n;

import java.util.List;

public final class FreeConsistDriving {

    private static final double CAB_LENGTH = 4.5;
    private static final double START_DEPTH = 1.6;

    private static volatile long drivingId;
    private static int cabEnd = 1;
    private static int notch;
    private static boolean seated;

    private FreeConsistDriving() {
    }

    public static void setDriving(long id, int end) {
        drivingId = id;
        cabEnd = end < 0 ? -1 : 1;
        notch = -TrainDynamics.MAX_BRAKE_NOTCH;
        seated = false;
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
        FreeConsistRiding.tick();
        final Minecraft minecraft = Minecraft.getInstance();
        final long id = drivingId;
        if (id == 0 || minecraft.player == null) {
            return;
        }
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        if (!seated && view != null) {
            FreeConsistRiding.boardAt(id, cabEnd > 0 ? 0 : view.cars() - 1, START_DEPTH, cabEnd < 0);
            seated = FreeConsistRiding.ridingId() == id;
        }
        if (seated) {
            if (FreeConsistRiding.ridingId() != id) {
                leave();
                return;
            }
            final double[] cab = FreeConsistRiding.cabLocal(id, cabEnd);
            if (cab != null && cab[0] > CAB_LENGTH) {
                leave();
                return;
            }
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
        final float dismount = FreeConsistRiding.dismountProgress();
        if (dismount > 0) {
            final int centerX = graphics.guiWidth() / 2;
            final int barY = graphics.guiHeight() / 2 + 12;
            graphics.fill(centerX - 31, barY - 1, centerX + 31, barY + 4, 0xC0000000);
            graphics.fill(centerX - 30, barY, centerX - 30 + Math.round(60 * dismount), barY + 3, 0xFFFFD43B);
        }
        if (drivingId == 0 || Minecraft.getInstance().screen instanceof DriverConsoleScreen) {
            return;
        }
        DriverDashboard.render(graphics, state(I18n.get("gui.rte.consist.hud.keys")));
    }

    private static void send(int mode, long id, int value) {
        cn.jstxjf_.rte.bridge.network.RteClientNetwork.sendToServer(new PacketConsistControl(mode, id, value));
    }

}
