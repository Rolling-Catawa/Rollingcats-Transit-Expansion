package cn.jstxjf_.rte.network;

import cn.jstxjf_.rte.bridge.network.RtePacket;
import cn.jstxjf_.rte.bridge.network.RtePacketReader;
import cn.jstxjf_.rte.bridge.network.RtePacketWriter;
import cn.jstxjf_.rte.data.ReverserStore;
import cn.jstxjf_.rte.mixin.VehicleAccessor;
import cn.jstxjf_.rte.physics.Reverser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.mtr.core.data.Siding;
import org.mtr.core.data.Vehicle;
import org.mtr.core.simulation.Simulator;

import java.util.ArrayList;
import java.util.Locale;

public class PacketReverser extends RtePacket {

    private static final int TOGGLE = 0;
    private static final int SYNC = 1;

    private final int mode;
    private final long vehicleId;
    private final String json;

    public PacketReverser(RtePacketReader receiver) {
        mode = receiver.readInt();
        vehicleId = receiver.readLong();
        json = receiver.readString();
    }

    private PacketReverser(int mode, long vehicleId, String json) {
        this.mode = mode;
        this.vehicleId = vehicleId;
        this.json = json;
    }

    public static PacketReverser toggle(long vehicleId) {
        return new PacketReverser(TOGGLE, vehicleId, "");
    }

    public static PacketReverser sync() {
        return new PacketReverser(SYNC, 0, ReverserStore.toJson());
    }

    @Override
    protected void write(RtePacketWriter sender) {
        sender.writeInt(mode);
        sender.writeLong(vehicleId);
        sender.writeString(json);
    }

    @Override
    protected void handleServer(MinecraftServer server, ServerPlayer player) {
        if (mode != TOGGLE || player == null) {
            return;
        }
        server.execute(() -> {
            final Simulator simulator;
            try {
                simulator = cn.jstxjf_.rte.bridge.MtrBridge.simulator(cn.jstxjf_.rte.compat.McCompat.serverLevel(player));
            } catch (Exception e) {
                return;
            }
            if (simulator == null) {
                return;
            }
            simulator.run(() -> {
                final Vehicle vehicle = find(simulator, vehicleId);
                if (vehicle == null || !isDriver(vehicle, player)) {
                    return;
                }
                final VehicleAccessor accessor = (VehicleAccessor) (Object) vehicle;
                if (!Reverser.canChange(accessor.getSpeed() * 1000)) {
                    server.execute(() -> player.displayClientMessage(Component.translatable("gui.rte.reverser.moving"), true));
                    return;
                }
                final Reverser next = ReverserStore.get(vehicleId).next();
                ReverserStore.set(vehicleId, next, accessor.getRailProgress());
                server.execute(() -> {
                    player.displayClientMessage(Component.translatable("gui.rte.reverser." + next.name().toLowerCase(Locale.ROOT)), true);
                    final PacketReverser packet = sync();
                    for (final ServerPlayer other : server.getPlayerList().getPlayers()) {
                        cn.jstxjf_.rte.bridge.network.RteNetwork.sendToPlayer(other, packet);
                    }
                });
            });
        });
    }

    @Override
    protected void handleClient() {
        if (mode == SYNC) {
            ReverserStore.replaceAll(json);
        }
    }

    private static Vehicle find(Simulator simulator, long id) {
        for (final Siding siding : new ArrayList<>(simulator.sidings)) {
            for (final Vehicle vehicle : new ArrayList<>(cn.jstxjf_.rte.compat.SidingCompat.vehicles(siding))) {
                if (vehicle.getId() == id) {
                    return vehicle;
                }
            }
        }
        return null;
    }

    private static boolean isDriver(Vehicle vehicle, ServerPlayer player) {
        final boolean[] driver = {false};
        vehicle.vehicleExtraData.iterateRidingEntities(entity -> {
            if (entity.uuid.equals(player.getUUID()) && entity.isDriver()) {
                driver[0] = true;
            }
        });
        return driver[0];
    }
}
