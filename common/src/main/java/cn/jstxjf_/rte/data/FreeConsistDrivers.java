package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.network.PacketConsistControl;
import cn.jstxjf_.rte.physics.HandleState;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FreeConsistDrivers {

    private static final Map<UUID, Session> DRIVERS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> RIDERS = new ConcurrentHashMap<>();

    private FreeConsistDrivers() {
    }

    public static void drive(ServerPlayer player, long consistId, int cabEnd, HandleState handle) {
        DRIVERS.values().removeIf(session -> session.consistId == consistId);
        final int end = cabEnd < 0 ? -1 : 1;
        DRIVERS.put(player.getUUID(), new Session(consistId, end));
        cn.jstxjf_.rte.bridge.network.RteNetwork.sendToPlayer(player, new PacketConsistControl(PacketConsistControl.DRIVING, consistId,
            HandleState.encode(end, handle)));
    }

    public static void leave(ServerPlayer player) {
        if (DRIVERS.remove(player.getUUID()) == null) {
            return;
        }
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

    public static boolean isDriven(long consistId) {
        for (final Session session : DRIVERS.values()) {
            if (session.consistId == consistId) {
                return true;
            }
        }
        return false;
    }

    public static void syncHandle(net.minecraft.server.MinecraftServer server, long consistId, HandleState handle) {
        for (final Map.Entry<UUID, Session> entry : DRIVERS.entrySet()) {
            if (entry.getValue().consistId != consistId) {
                continue;
            }
            final ServerPlayer driver = server.getPlayerList().getPlayer(entry.getKey());
            if (driver != null) {
                cn.jstxjf_.rte.bridge.network.RteNetwork.sendToPlayer(driver, new PacketConsistControl(PacketConsistControl.HANDLE_SYNC, consistId,
                    HandleState.encode(entry.getValue().cabEnd, handle)));
            }
        }
    }

    public static int cabEndOf(long consistId) {
        for (final Session session : DRIVERS.values()) {
            if (session.consistId == consistId) {
                return session.cabEnd;
            }
        }
        return 1;
    }

    public static int cabEnd(ServerPlayer player) {
        final Session session = DRIVERS.get(player.getUUID());
        return session == null ? 1 : session.cabEnd;
    }

    private record Session(long consistId, int cabEnd) {
    }
}
