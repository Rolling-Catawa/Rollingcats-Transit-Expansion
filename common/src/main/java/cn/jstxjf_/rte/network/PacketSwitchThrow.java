package cn.jstxjf_.rte.network;

import cn.jstxjf_.rte.bridge.network.RtePacket;
import cn.jstxjf_.rte.bridge.network.RtePacketReader;
import cn.jstxjf_.rte.bridge.network.RtePacketWriter;
import cn.jstxjf_.rte.data.FreeConsistService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class PacketSwitchThrow extends RtePacket {

    private final long x;
    private final long y;
    private final long z;

    public PacketSwitchThrow(RtePacketReader receiver) {
        x = receiver.readLong();
        y = receiver.readLong();
        z = receiver.readLong();
    }

    public PacketSwitchThrow(long x, long y, long z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    protected void write(RtePacketWriter sender) {
        sender.writeLong(x);
        sender.writeLong(y);
        sender.writeLong(z);
    }

    @Override
    protected void handleServer(MinecraftServer server, ServerPlayer player) {
        if (player != null) {
            server.execute(() -> FreeConsistService.throwAt(cn.jstxjf_.rte.compat.McCompat.serverLevel(player), player, x, y, z));
        }
    }
}
