package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.network.PacketConsistControl;
import cn.jstxjf_.rte.physics.TrainDynamics;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FreeConsistDrivers {

    private static final Map<UUID, Session> DRIVERS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> RIDERS = new ConcurrentHashMap<>();

    private FreeConsistDrivers() {
    }

    public static void drive(ServerPlayer player, long consistId, int cabEnd) {
        DRIVERS.values().removeIf(session -> session.consistId == consistId);
        final int end = cabEnd < 0 ? -1 : 1;
        DRIVERS.put(player.getUUID(), new Session(consistId, end));
        cn.jstxjf_.rte.bridge.network.RteNetwork.sendToPlayer(player, new PacketConsistControl(PacketConsistControl.DRIVING, consistId, end));
    }

    public static void leave(ServerPlayer player) {
        final Session session = DRIVERS.remove(player.getUUID());
        if (session == null) {
            return;
        }
        FreeConsistService.edit(cn.jstxjf_.rte.compat.McCompat.serverLevel(player), context -> {
            final cn.jstxjf_.rte.consist.ConsistWorld.FreeConsist consist = context.world().find(session.consistId);
            if (consist != null) {
                PacketConsistControl.applyNotch(consist, -TrainDynamics.MAX_BRAKE_NOTCH);
            }
        });
        cn.jstxjf_.rte.bridge.network.RteNetwork.sendToPlayer(player, new PacketConsistControl(PacketConsistControl.DRIVING, 0, 0));
    }

    public static void keepAboard(net.minecraft.server.level.ServerLevel level) {
        if (DRIVERS.isEmpty() && RIDERS.isEmpty()) {
            return;
        }
        for (final ServerPlayer player : level.players()) {
            if (DRIVERS.containsKey(player.getUUID()) || RIDERS.containsKey(player.getUUID())) {
                player.fallDistance = 0;
                ((cn.jstxjf_.rte.mixin.ServerGamePacketListenerFloatAccessor) player.connection).rte$setAboveGroundTickCount(0);
            }
        }
    }

    public static void aboard(ServerPlayer player, long consistId) {
        if (consistId == 0) {
            RIDERS.remove(player.getUUID());
        } else {
            RIDERS.put(player.getUUID(), consistId);
        }
    }

    public static long drivenBy(ServerPlayer player) {
        final Session session = DRIVERS.get(player.getUUID());
        return session == null ? 0 : session.consistId;
    }

    public static int cabEnd(ServerPlayer player) {
        final Session session = DRIVERS.get(player.getUUID());
        return session == null ? 1 : session.cabEnd;
    }

    private record Session(long consistId, int cabEnd) {
    }
}
