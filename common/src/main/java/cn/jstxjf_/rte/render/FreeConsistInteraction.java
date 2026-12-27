package cn.jstxjf_.rte.render;

import cn.jstxjf_.rte.network.PacketConsistControl;
import cn.jstxjf_.rte.render.console.ConsistMenuScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class FreeConsistInteraction {

    private static final double REACH = 6;
    private static final double STEP = 0.1;
    private static final double HEIGHT = 4.2;
    private static final double DEFAULT_WIDTH = 3;

    private FreeConsistInteraction() {
    }

    public static boolean tryUse() {
        try {
            return use();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean use() {
        final Minecraft minecraft = Minecraft.getInstance();
        final LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return false;
        }
        if (!PacketConsistControl.isDriverKey(player.getMainHandItem().getItem()) && !PacketConsistControl.isDriverKey(player.getOffhandItem().getItem())) {
            return false;
        }
        if (!minecraft.level.dimension().location().toString().equals(FreeConsistClient.dimension())) {
            return false;
        }
        final Hit hit = pick(player.getEyePosition(), player.getViewVector(1));
        if (hit == null) {
            return false;
        }
        if (player.isShiftKeyDown()) {
            minecraft.setScreen(new ConsistMenuScreen(hit.consistId, hit.carIndex, hit.cars, hit.end));
            return true;
        }
        cn.jstxjf_.rte.bridge.network.RteClientNetwork.sendToServer(new PacketConsistControl(PacketConsistControl.REQUEST_DRIVE, hit.consistId, hit.end));
        return true;
    }

    private static Hit pick(Vec3 eye, Vec3 look) {
        for (double t = 0; t <= REACH; t += STEP) {
            final double px = eye.x + look.x * t;
            final double py = eye.y + look.y * t;
            final double pz = eye.z + look.z * t;
            for (final FreeConsistClient.View view : FreeConsistClient.views()) {
                for (int index = 0; index < view.cars(); index++) {
                    final double[] car = FreeConsistClient.carPoints(view.id(), index);
                    if (car != null && inside(view.id(), index, car, px, py, pz)) {
                        return new Hit(view.id(), index, view.cars(), nearerEnd(view, px, pz));
                    }
                }
            }
        }
        return null;
    }

    private static boolean inside(long id, int index, double[] car, double px, double py, double pz) {
        final double length = Math.hypot(car[3] - car[0], car[5] - car[2]);
        if (length < 1e-6) {
            return false;
        }
        final double ux = (car[3] - car[0]) / length;
        final double uz = (car[5] - car[2]) / length;
        final double dx = px - car[0];
        final double dz = pz - car[2];
        final double along = dx * ux + dz * uz;
        final double side = -dx * uz + dz * ux;
        final FreeConsistClient.Definition definition = FreeConsistClient.definition(id, index);
        final double width = definition == null || !(definition.width() > 0) ? DEFAULT_WIDTH : definition.width();
        final double floor = Math.min(car[1], car[4]) - 0.2;
        return along >= 0 && along <= length && Math.abs(side) <= width / 2 && py >= floor && py <= floor + HEIGHT;
    }

    private static int nearerEnd(FreeConsistClient.View view, double px, double pz) {
        final double[] first = FreeConsistClient.carPoints(view.id(), 0);
        final double[] last = FreeConsistClient.carPoints(view.id(), view.cars() - 1);
        if (first == null || last == null) {
            return 1;
        }
        final double front = Math.hypot(px - first[0], pz - first[2]);
        final double rear = Math.hypot(px - last[3], pz - last[5]);
        return front <= rear ? 1 : -1;
    }

    private record Hit(long consistId, int carIndex, int cars, int end) {
    }
}
