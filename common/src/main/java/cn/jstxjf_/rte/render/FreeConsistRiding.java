package cn.jstxjf_.rte.render;

import cn.jstxjf_.rte.network.PacketConsistControl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class FreeConsistRiding {

    public static final double FLOOR = 1.0;

    private static final double DEFAULT_WIDTH = 3;
    private static final double STAND_TOLERANCE = 0.2;
    private static final double FALL_LIMIT = 3;

    private static long ridingId;
    private static List<CarFrame> lastFrames;
    private static double standY;

    private FreeConsistRiding() {
    }

    public static long ridingId() {
        return ridingId;
    }

    public static void boardAt(long consistId, int carIndex, double depth, boolean fromRear) {
        final LocalPlayer player = Minecraft.getInstance().player;
        final FreeConsistClient.View view = FreeConsistClient.view(consistId);
        if (player == null || view == null || player.isSpectator()) {
            return;
        }
        final List<CarFrame> frames = frames(view);
        if (frames.isEmpty()) {
            return;
        }
        final CarFrame car = frames.get(Math.max(0, Math.min(frames.size() - 1, carIndex)));
        final double along = fromRear ? car.length - depth : depth;
        final double[] point = car.point(along, 0, 0);
        // An explicit cab boarding is walking/riding, not creative flight.
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        player.setPos(point[0], point[1], point[2]);
        player.xo = point[0];
        player.xOld = point[0];
        player.yo = point[1];
        player.yOld = point[1];
        player.zo = point[2];
        player.zOld = point[2];
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        final double headingX = fromRear ? car.ux : -car.ux;
        final double headingZ = fromRear ? car.uz : -car.uz;
        final float yaw = (float) Math.toDegrees(Math.atan2(-headingX, headingZ));
        turn(player, yaw - player.getYRot());
        standY = point[1];
        setRiding(consistId);
        lastFrames = frames;
    }

    public static void tick() {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || player.getAbilities().flying
                || (ridingId != 0 && FreeConsistClient.view(ridingId) == null)) {
            setRiding(0);
            return;
        }
        if (!cn.jstxjf_.rte.compat.McCompat.onGround(player)) {
            if (ridingId != 0 && player.getY() < standY - FALL_LIMIT) {
                setRiding(0);
            }
            return;
        }
        for (final FreeConsistClient.View view : FreeConsistClient.views()) {
            final List<CarFrame> frames = frames(view);
            for (final CarFrame car : frames) {
                final double[] local = car.local(player.getX(), player.getZ());
                if (local[0] < 0 || local[0] > car.length || Math.abs(local[1]) > car.width / 2) {
                    continue;
                }
                final double floor = car.floorY(local[0]);
                final double roof = floor + roofHeight();
                if (Math.abs(player.getY() - floor) <= STAND_TOLERANCE || Math.abs(player.getY() - roof) <= STAND_TOLERANCE) {
                    standY = player.getY();
                    if (ridingId != view.id()) {
                        setRiding(view.id());
                        lastFrames = frames;
                    }
                    return;
                }
            }
        }
        setRiding(0);
    }

    public static void frame() {
        final LocalPlayer player = Minecraft.getInstance().player;
        final long id = ridingId;
        if (player == null || id == 0) {
            return;
        }
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        final List<CarFrame> frames = view == null ? List.of() : frames(view);
        if (frames.isEmpty()) {
            return;
        }
        final List<CarFrame> previous = lastFrames;
        lastFrames = frames;
        if (previous == null || previous.size() != frames.size()) {
            return;
        }
        final int index = containing(previous, player.getX(), player.getZ());
        final CarFrame before = previous.get(index);
        final CarFrame now = frames.get(index);
        final double[] local = before.local(player.getX(), player.getZ());
        final double height = player.getY() - before.floorY(local[0]);
        final double[] point = now.point(local[0], local[1], height);
        final double shiftX = point[0] - player.getX();
        final double shiftY = point[1] - player.getY();
        final double shiftZ = point[2] - player.getZ();
        player.setPos(point[0], point[1], point[2]);
        player.xo += shiftX;
        player.xOld += shiftX;
        player.yo += shiftY;
        player.yOld += shiftY;
        player.zo += shiftZ;
        player.zOld += shiftZ;
        standY += shiftY;
        final float turn = (float) Math.toDegrees(Math.atan2(now.uz, now.ux) - Math.atan2(before.uz, before.ux));
        final float wrapped = ((turn + 540F) % 360F) - 180F;
        turn(player, wrapped);
        player.fallDistance = 0;
    }

    private static void turn(LocalPlayer player, float degrees) {
        player.setYRot(player.getYRot() + degrees);
        player.yRotO += degrees;
        player.setYHeadRot(player.getYHeadRot() + degrees);
        player.yHeadRotO += degrees;
        player.yBodyRot += degrees;
        player.yBodyRotO += degrees;
    }

    public static double[] cabLocal(long consistId, int cabEnd) {
        final LocalPlayer player = Minecraft.getInstance().player;
        final FreeConsistClient.View view = FreeConsistClient.view(consistId);
        if (player == null || view == null || ridingId != consistId) {
            return null;
        }
        final List<CarFrame> frames = frames(view);
        if (frames.isEmpty()) {
            return null;
        }
        final CarFrame cab = frames.get(cabEnd > 0 ? 0 : frames.size() - 1);
        final double[] local = cab.local(player.getX(), player.getZ());
        return new double[]{cabEnd > 0 ? local[0] : cab.length - local[0], local[1]};
    }

    private static double roofHeight() {
        return Math.max(1, Math.min(8, cn.jstxjf_.rte.ClientConfig.trainCollisionHeight));
    }

    private static void setRiding(long id) {
        if (ridingId == id) {
            return;
        }
        ridingId = id;
        if (id == 0) {
            lastFrames = null;
            FreeConsistDriving.leave();
        }
        if (Minecraft.getInstance().getConnection() != null) {
            cn.jstxjf_.rte.bridge.network.RteClientNetwork.sendToServer(new PacketConsistControl(PacketConsistControl.ABOARD, id, 0));
        }
    }

    private static int containing(List<CarFrame> frames, double x, double z) {
        int best = 0;
        double bestOutside = Double.MAX_VALUE;
        for (int i = 0; i < frames.size(); i++) {
            final CarFrame car = frames.get(i);
            final double along = car.local(x, z)[0];
            final double outside = along < 0 ? -along : along > car.length ? along - car.length : 0;
            if (outside < bestOutside) {
                bestOutside = outside;
                best = i;
            }
        }
        return best;
    }

    private static List<CarFrame> frames(FreeConsistClient.View view) {
        final List<CarFrame> frames = new ArrayList<>(view.cars());
        for (int index = 0; index < view.cars(); index++) {
            final double[] points = FreeConsistClient.carPoints(view.id(), index);
            if (points == null) {
                return List.of();
            }
            final double length = Math.hypot(points[3] - points[0], points[5] - points[2]);
            if (length < 1e-6) {
                return List.of();
            }
            final FreeConsistClient.Definition definition = FreeConsistClient.definition(view.id(), index);
            final double width = definition == null || !(definition.width() > 0) ? DEFAULT_WIDTH : definition.width();
            frames.add(new CarFrame(points[0], points[1], points[2], points[4], (points[3] - points[0]) / length, (points[5] - points[2]) / length, length, width));
        }
        return frames;
    }

    private record CarFrame(double x, double y, double z, double rearY, double ux, double uz, double length, double width) {

        double[] local(double px, double pz) {
            final double dx = px - x;
            final double dz = pz - z;
            return new double[]{dx * ux + dz * uz, -dx * uz + dz * ux};
        }

        double floorY(double along) {
            return y + (rearY - y) * Math.max(0, Math.min(1, along / length)) + FLOOR;
        }

        double[] point(double along, double side, double height) {
            return new double[]{x + ux * along - uz * side, floorY(along) + height, z + uz * along + ux * side};
        }
    }
}
