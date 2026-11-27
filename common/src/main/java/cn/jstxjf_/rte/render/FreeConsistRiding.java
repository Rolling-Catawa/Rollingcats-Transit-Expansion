package cn.jstxjf_.rte.render;

import cn.jstxjf_.rte.network.PacketConsistControl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class FreeConsistRiding {

    public static final double FLOOR = 1.0;

    private static final double WALL_MARGIN = 0.35;
    private static final double END_MARGIN = 0.4;
    private static final double DEFAULT_WIDTH = 3;
    private static final double BOARD_HEIGHT = 1.2;
    private static final int DISMOUNT_TICKS = 20;
    private static final long LOST_MILLIS = 1500;

    private static long ridingId;
    private static List<CarFrame> lastFrames;
    private static int sneakTicks;
    private static long lostSince;

    private FreeConsistRiding() {
    }

    public static long ridingId() {
        return ridingId;
    }

    public static float dismountProgress() {
        return ridingId == 0 ? 0 : Math.min(1, sneakTicks / (float) DISMOUNT_TICKS);
    }

    public static void boardAt(long consistId, int carIndex, double depth, boolean fromRear) {
        final LocalPlayer player = Minecraft.getInstance().player;
        final FreeConsistClient.View view = FreeConsistClient.view(consistId);
        if (player == null || view == null) {
            return;
        }
        final List<CarFrame> frames = frames(view);
        if (frames.isEmpty()) {
            return;
        }
        final CarFrame car = frames.get(Math.max(0, Math.min(frames.size() - 1, carIndex)));
        final double along = fromRear ? car.length - depth : depth;
        final double[] point = car.point(along, 0);
        place(player, point[0], point[1], point[2]);
        final double headingX = fromRear ? car.ux : -car.ux;
        final double headingZ = fromRear ? car.uz : -car.uz;
        final float yaw = (float) Math.toDegrees(Math.atan2(-headingX, headingZ));
        player.setYRot(yaw);
        player.yRotO = yaw;
        setRiding(consistId);
        lastFrames = frames;
    }

    public static void tick() {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            setRiding(0);
            return;
        }
        if (ridingId == 0) {
            tryBoard(player);
            return;
        }
        if (player.isShiftKeyDown() && Minecraft.getInstance().screen == null) {
            if (++sneakTicks >= DISMOUNT_TICKS) {
                dismount(player);
            }
        } else {
            sneakTicks = 0;
        }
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
            if (lostSince == 0) {
                lostSince = System.currentTimeMillis();
            } else if (System.currentTimeMillis() - lostSince > LOST_MILLIS) {
                setRiding(0);
            }
            return;
        }
        lostSince = 0;
        final List<CarFrame> previous = lastFrames;
        lastFrames = frames;
        if (previous == null) {
            return;
        }
        if (previous.size() != frames.size()) {
            ridingId = 0;
            lastFrames = null;
            return;
        }
        final int index = containing(previous, player.getX(), player.getZ());
        final CarFrame before = previous.get(index);
        final CarFrame now = frames.get(index);
        final double[] local = before.local(player.getX(), player.getZ());
        final double halfWidth = now.width / 2 - WALL_MARGIN;
        double along = local[0];
        if (index == 0) {
            along = Math.max(END_MARGIN, along);
        }
        if (index == frames.size() - 1) {
            along = Math.min(now.length - END_MARGIN, along);
        }
        final double side = Math.max(-halfWidth, Math.min(halfWidth, local[1]));
        final double[] point = now.point(along, side);
        final double shiftX = point[0] - player.getX();
        final double shiftZ = point[2] - player.getZ();
        player.setPos(point[0], point[1], point[2]);
        player.xo += shiftX;
        player.xOld += shiftX;
        player.zo += shiftZ;
        player.zOld += shiftZ;
        player.yo = point[1];
        player.yOld = point[1];
        final float turn = (float) Math.toDegrees(Math.atan2(now.uz, now.ux) - Math.atan2(before.uz, before.ux));
        final float wrapped = ((turn + 540F) % 360F) - 180F;
        player.setYRot(player.getYRot() + wrapped);
        player.yRotO += wrapped;
        final Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, 0, motion.z);
        player.setOnGround(true);
        player.fallDistance = 0;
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

    private static void tryBoard(LocalPlayer player) {
        final double feet = player.getY();
        for (final FreeConsistClient.View view : FreeConsistClient.views()) {
            final List<CarFrame> frames = frames(view);
            for (final CarFrame car : frames) {
                final double[] local = car.local(player.getX(), player.getZ());
                if (local[0] < 0 || local[0] > car.length || Math.abs(local[1]) > car.width / 2 - 0.1) {
                    continue;
                }
                final double floor = car.floorY(local[0]);
                if (feet >= floor - BOARD_HEIGHT && feet <= floor + BOARD_HEIGHT) {
                    setRiding(view.id());
                    lastFrames = frames;
                    return;
                }
            }
        }
    }

    private static void dismount(LocalPlayer player) {
        final List<CarFrame> frames = lastFrames;
        if (frames != null && !frames.isEmpty()) {
            final CarFrame car = frames.get(containing(frames, player.getX(), player.getZ()));
            final double[] local = car.local(player.getX(), player.getZ());
            final double side = (local[1] >= 0 ? 1 : -1) * (car.width / 2 + 0.8);
            final double[] point = car.point(Math.max(0, Math.min(car.length, local[0])), side);
            place(player, point[0], point[1], point[2]);
        }
        FreeConsistDriving.leave();
        setRiding(0);
    }

    private static void place(LocalPlayer player, double x, double y, double z) {
        player.setPos(x, y, z);
        player.xo = x;
        player.xOld = x;
        player.yo = y;
        player.yOld = y;
        player.zo = z;
        player.zOld = z;
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }

    private static void setRiding(long id) {
        if (ridingId == id) {
            return;
        }
        ridingId = id;
        sneakTicks = 0;
        lostSince = 0;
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

        double[] point(double along, double side) {
            return new double[]{x + ux * along - uz * side, floorY(along), z + uz * along + ux * side};
        }
    }
}
