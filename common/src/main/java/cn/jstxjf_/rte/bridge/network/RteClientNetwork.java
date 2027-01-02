package cn.jstxjf_.rte.bridge.network;

import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import org.mtr.mod.InitClient;

import java.lang.ref.WeakReference;

public final class RteClientNetwork {

    private static WeakReference<Connection> confirmedServer = new WeakReference<>(null);

    private RteClientNetwork() {
    }

    public static void confirmServer(Connection connection) {
        confirmedServer = new WeakReference<>(connection);
    }

    public static boolean hasRteServer() {
        final Minecraft client = Minecraft.getInstance();
        final var listener = client.getConnection();
        return client.hasSingleplayerServer() || listener != null && listener.getConnection() == confirmedServer.get();
    }

    public static void sendToServer(RtePacket packet) {
        InitClient.REGISTRY_CLIENT.sendPacketToServer(packet);
    }
}
