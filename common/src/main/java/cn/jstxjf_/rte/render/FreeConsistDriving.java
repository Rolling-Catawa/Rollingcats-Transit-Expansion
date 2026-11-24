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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
        final double[] cab = cab(view);
        if (cab != null) {
            player.setPos(cab[0], cab[1] + EYE_LIFT, cab[2]);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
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

    public static void renderHud(GuiGraphics graphics) {
        final long id = drivingId;
        if (id == 0) {
            return;
        }
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        final Minecraft minecraft = Minecraft.getInstance();
        final List<String> lines = new ArrayList<>();
        if (view == null) {
            lines.add(I18n.get("gui.rte.consist.hud.lost", id));
        } else {
            lines.add(I18n.get("gui.rte.consist.hud.state", id, Math.round(Math.abs(view.speed()) * 3.6), notchLabel(notch),
                I18n.get("gui.rte.reverser.short." + (view.direction() > 0 ? "forward" : view.direction() < 0 ? "reverse" : "neutral"))));
            if (view.branches().isEmpty()) {
                lines.add(I18n.get("gui.rte.consist.hud.no_junction"));
            } else {
                final StringBuilder branches = new StringBuilder();
                for (int i = 0; i < view.branches().size(); i++) {
                    final String side = I18n.get("gui.rte.consist.side." + view.branches().get(i).toLowerCase(Locale.ROOT));
                    branches.append(i == 0 ? "" : "  ").append(i == view.selected() ? "[" + side + "]" : side);
                }
                lines.add(I18n.get("gui.rte.consist.hud.junction", Math.round(view.junctionDistance()), branches));
            }
        }
        lines.add(I18n.get("gui.rte.consist.hud.keys"));
        int width = 0;
        for (final String line : lines) {
            width = Math.max(width, minecraft.font.width(line));
        }
        final int lineHeight = minecraft.font.lineHeight + 2;
        final int x = 12;
        final int y = graphics.guiHeight() - lines.size() * lineHeight - 42;
        graphics.fill(x - 6, y - 5, x + width + 6, y + lines.size() * lineHeight + 3, 0xA0101010);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(minecraft.font, lines.get(i), x, y + i * lineHeight, i == 1 && view != null && !view.branches().isEmpty() ? 0xFFFFDD55 : 0xFFF2F2F2, false);
        }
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
