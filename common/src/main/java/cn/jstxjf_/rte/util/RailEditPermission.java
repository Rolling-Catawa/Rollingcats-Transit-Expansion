package cn.jstxjf_.rte.util;

public final class RailEditPermission {

    private static final int OP_LEVEL = 2;
    private static final double SAMPLE_STEP = 8;
    private static final int MAX_SAMPLES = 512;

    private RailEditPermission() {
    }

    public static boolean allowed(net.minecraft.server.level.ServerPlayer player, double x, double y, double z) {
        if (player == null) {
            return true;
        }
        return RailEditRules.allowed(player.hasPermissions(OP_LEVEL), player.mayBuild(), player.distanceToSqr(x, y, z));
    }

    public static boolean allowedAt(net.minecraft.server.level.ServerPlayer player, long packedPos) {
        final net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.of(packedPos);
        return allowed(player, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
    }

    public static boolean allowedAll(net.minecraft.server.level.ServerPlayer player, java.util.List<long[]> packedPositions) {
        for (final long[] entry : packedPositions) {
            if (entry == null || entry.length == 0 || !allowedAt(player, entry[0])) {
                return false;
            }
        }
        return true;
    }

    public static boolean allowedRail(net.minecraft.server.level.ServerPlayer player, org.mtr.core.data.Rail rail) {
        if (player == null) {
            return true;
        }
        if (rail == null) {
            return player.hasPermissions(OP_LEVEL);
        }
        final org.mtr.core.data.Position p1 = ((cn.jstxjf_.rte.mixin.RailAccessor) (Object) rail).rte$getPosition1();
        final org.mtr.core.data.Position p2 = ((cn.jstxjf_.rte.mixin.RailAccessor) (Object) rail).rte$getPosition2();
        if (p1 == null || p2 == null) {
            return player.hasPermissions(OP_LEVEL);
        }
        return allowed(player, p1.getX() + 0.5, p1.getY(), p1.getZ() + 0.5)
            && allowed(player, p2.getX() + 0.5, p2.getY(), p2.getZ() + 0.5);
    }

    public static boolean allowedRailId(net.minecraft.server.level.ServerPlayer player, String railId) {
        if (player == null || railId == null || railId.isEmpty()) {
            return true;
        }
        final org.mtr.core.data.Rail rail = serverRail(player, railId);
        return rail == null || allowedExistingRail(player, rail);
    }

    public static boolean allowedRailUpdate(net.minecraft.server.level.ServerPlayer player, org.mtr.core.data.Rail updated) {
        final org.mtr.core.data.Rail existing = player == null ? null : serverRail(player, updated.getHexId());
        return existing == null ? allowedRail(player, updated) : allowedExistingRail(player, existing);
    }

    public static void rejectRailEdit(String packet, net.minecraft.server.level.ServerPlayer player, String... railIds) {
        logRejected(packet, player);
        if (player == null) {
            return;
        }
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
            player.mayBuild() ? "gui.rte.rail_edit.too_far" : "gui.rte.rail_edit.not_allowed", (int) RailEditRules.MAX_EDIT_DISTANCE), true);
        final java.util.List<String> unknown = new java.util.ArrayList<>();
        for (final String railId : new java.util.LinkedHashSet<>(java.util.Arrays.asList(railIds))) {
            final org.mtr.core.data.Rail rail = serverRail(player, railId);
            if (rail != null) {
                cn.jstxjf_.rte.bridge.MtrBridge.sendRailToServer(cn.jstxjf_.rte.compat.McCompat.serverLevel(player), rail);
            } else if (railId != null && !railId.isEmpty()) {
                unknown.add(railId);
            }
        }
        if (!unknown.isEmpty()) {
            cn.jstxjf_.rte.bridge.network.RteNetwork.sendToPlayer(player, new cn.jstxjf_.rte.network.PacketRemoveClientRails(unknown));
        }
    }

    private static org.mtr.core.data.Rail serverRail(net.minecraft.server.level.ServerPlayer player, String railId) {
        if (railId == null || railId.isEmpty()) {
            return null;
        }
        try {
            final org.mtr.core.simulation.Simulator simulator = cn.jstxjf_.rte.bridge.MtrBridge.simulator(cn.jstxjf_.rte.compat.McCompat.serverLevel(player));
            return simulator == null ? null : simulator.railIdMap.get(railId);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean allowedExistingRail(net.minecraft.server.level.ServerPlayer player, org.mtr.core.data.Rail rail) {
        if (allowedRail(player, rail)) {
            return true;
        }
        final double[] points = samplePoints((cn.jstxjf_.rte.data.RailExtraSupplier) (Object) rail);
        return RailEditRules.allowed(player.hasPermissions(OP_LEVEL), player.mayBuild(),
            RailEditRules.nearestDistanceSq(player.getX(), player.getY(), player.getZ(), points));
    }

    private static double[] samplePoints(cn.jstxjf_.rte.data.RailExtraSupplier rail) {
        final double length = rail.getLength();
        if (!Double.isFinite(length) || length <= 0) {
            return new double[0];
        }
        final int segments = (int) Math.max(1, Math.min(MAX_SAMPLES, Math.ceil(length / SAMPLE_STEP)));
        final double[] points = new double[(segments + 1) * 3];
        for (int i = 0; i <= segments; i++) {
            final net.minecraft.world.phys.Vec3 position = rail.getPosition(length * i / segments);
            points[i * 3] = position.x;
            points[i * 3 + 1] = position.y;
            points[i * 3 + 2] = position.z;
        }
        return points;
    }

    public static void logRejected(String packet, net.minecraft.server.level.ServerPlayer player) {
        cn.jstxjf_.rte.RTE.LOGGER.warn("[RailEdit] rejected {} from {}", packet,
            player == null ? "?" : player.getGameProfile().getName());
    }
}
