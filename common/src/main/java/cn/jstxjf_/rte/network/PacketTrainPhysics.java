package cn.jstxjf_.rte.network;

import cn.jstxjf_.rte.bridge.network.RtePacket;
import cn.jstxjf_.rte.bridge.network.RtePacketReader;
import cn.jstxjf_.rte.bridge.network.RtePacketWriter;
import cn.jstxjf_.rte.data.TrainPhysicsStore;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class PacketTrainPhysics extends RtePacket {

    private final boolean enabled;
    private final String json;

    public PacketTrainPhysics(RtePacketReader receiver) {
        enabled = receiver.readBoolean();
        json = receiver.readString();
    }

    public PacketTrainPhysics() {
        enabled = TrainPhysicsStore.enabled();
        json = TrainPhysicsStore.json();
    }

    @Override
    protected void write(RtePacketWriter sender) {
        sender.writeBoolean(enabled);
        sender.writeString(json);
    }

    @Override
    protected void handleServer(MinecraftServer server, ServerPlayer player) {
    }

    @Override
    protected void handleClient() {
        TrainPhysicsStore.replace(enabled, json);
    }

    public static void broadcast(MinecraftServer server) {
        if (server == null) {
            return;
        }
        final PacketTrainPhysics packet = new PacketTrainPhysics();
        for (final ServerPlayer player : server.getPlayerList().getPlayers()) {
            cn.jstxjf_.rte.bridge.network.RteNetwork.sendToPlayer(player, packet);
        }
    }
}
