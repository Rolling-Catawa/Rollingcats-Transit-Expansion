package cn.jstxjf_.rte.network;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.RTEConfig;
import cn.jstxjf_.rte.bridge.network.RteNetwork;
import cn.jstxjf_.rte.bridge.network.RtePacket;
import cn.jstxjf_.rte.bridge.network.RtePacketReader;
import cn.jstxjf_.rte.bridge.network.RtePacketWriter;
import cn.jstxjf_.rte.data.ServerOption;
import cn.jstxjf_.rte.data.TrainPhysicsStore;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class PacketServerConfig extends RtePacket {

    private static final int REQUEST = -1;
    private static final int PERMISSION_LEVEL = 4;
    private static final int MAX_SNAPSHOT_OPTIONS = 256;

    private final int changedOption;
    private final int changedValue;
    private final boolean editable;
    private final int[] values;

    private PacketServerConfig(int changedOption, int changedValue, boolean editable, int[] values) {
        this.changedOption = changedOption;
        this.changedValue = changedValue;
        this.editable = editable;
        this.values = values;
    }

    public PacketServerConfig(RtePacketReader receiver) {
        changedOption = receiver.readInt();
        changedValue = receiver.readInt();
        editable = receiver.readBoolean();
        final int count = Math.max(0, Math.min(MAX_SNAPSHOT_OPTIONS, receiver.readInt()));
        values = new int[count];
        for (int i = 0; i < count; i++) {
            values[i] = receiver.readInt();
        }
    }

    public static PacketServerConfig request() {
        return new PacketServerConfig(REQUEST, 0, false, new int[0]);
    }

    public static PacketServerConfig change(ServerOption option, int value) {
        return new PacketServerConfig(option.ordinal(), value, false, new int[0]);
    }

    private static PacketServerConfig snapshot(boolean editable) {
        final ServerOption[] options = ServerOption.values();
        final int[] values = new int[options.length];
        for (int i = 0; i < options.length; i++) {
            values[i] = options[i].get();
        }
        return new PacketServerConfig(REQUEST, 0, editable, values);
    }

    @Override
    protected void write(RtePacketWriter sender) {
        sender.writeInt(changedOption);
        sender.writeInt(changedValue);
        sender.writeBoolean(editable);
        sender.writeInt(values.length);
        for (final int value : values) {
            sender.writeInt(value);
        }
    }

    @Override
    protected void handleServer(MinecraftServer server, ServerPlayer player) {
        server.execute(() -> {
            if (player == null) {
                return;
            }
            final boolean allowed = player.hasPermissions(PERMISSION_LEVEL) || server.isSingleplayerOwner(player.getGameProfile());
            if (changedOption >= 0 && changedOption < ServerOption.values().length) {
                final ServerOption option = ServerOption.values()[changedOption];
                if (allowed) {
                    apply(server, player, option);
                } else {
                    RTE.LOGGER.warn("[ServerConfig] rejected change of {} from {}", option.key, player.getGameProfile().getName());
                }
            }
            RteNetwork.sendToPlayer(player, snapshot(allowed));
        });
    }

    private void apply(MinecraftServer server, ServerPlayer player, ServerOption option) {
        final int previous = option.get();
        option.set(changedValue);
        if (option.get() == previous) {
            return;
        }
        RTEConfig.save();
        RTE.LOGGER.info("[ServerConfig] {} changed {} from {} to {}", player.getGameProfile().getName(), option.key, previous, option.get());
        if (option == ServerOption.REALISTIC_DRIVING) {
            TrainPhysicsStore.replace(RTEConfig.realisticManualDriving, TrainPhysicsStore.json());
            PacketTrainPhysics.broadcast(server);
        }
        for (final ServerPlayer other : server.getPlayerList().getPlayers()) {
            RteNetwork.sendToPlayer(other, new PacketVersionCheck());
        }
    }

    @Override
    protected void handleClient() {
        ClientHandler.accept(editable, values);
    }

    private static final class ClientHandler {

        private static void accept(boolean editable, int[] values) {
            net.minecraft.client.Minecraft.getInstance().execute(() -> cn.jstxjf_.rte.gui.imgui.ServerConfigPanel.receive(editable, values));
        }
    }
}
