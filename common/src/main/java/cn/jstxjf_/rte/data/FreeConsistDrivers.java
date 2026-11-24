package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.network.PacketConsistControl;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FreeConsistDrivers {

    private static final Map<UUID, Long> DRIVERS = new ConcurrentHashMap<>();

    private FreeConsistDrivers() {
    }

    public static void drive(ServerPlayer player, long consistId) {
        DRIVERS.values().remove(consistId);
        DRIVERS.put(player.getUUID(), consistId);
        cn.jstxjf_.rte.bridge.network.RteNetwork.sendToPlayer(player, new PacketConsistControl(PacketConsistControl.DRIVING, consistId, 0));
    }

    public static void leave(ServerPlayer player) {
        if (DRIVERS.remove(player.getUUID()) != null) {
            cn.jstxjf_.rte.bridge.network.RteNetwork.sendToPlayer(player, new PacketConsistControl(PacketConsistControl.DRIVING, 0, 0));
        }
    }

    public static long drivenBy(ServerPlayer player) {
        return DRIVERS.getOrDefault(player.getUUID(), 0L);
    }
}
