package cn.jstxjf_.rte.network;

import cn.jstxjf_.rte.bridge.network.RtePacket;
import cn.jstxjf_.rte.bridge.network.RtePacketReader;
import cn.jstxjf_.rte.bridge.network.RtePacketWriter;
import cn.jstxjf_.rte.consist.ConsistWorld;
import cn.jstxjf_.rte.consist.PartRules;
import cn.jstxjf_.rte.data.FreeConsistDrivers;
import cn.jstxjf_.rte.data.FreeConsistService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class PacketConsistPart extends RtePacket {

    public static final int ALL_CARS = -1;

    private final long consistId;
    private final int car;
    private final String name;
    private final double value;

    public PacketConsistPart(RtePacketReader receiver) {
        consistId = receiver.readLong();
        car = receiver.readInt();
        name = receiver.readString();
        value = receiver.readDouble();
    }

    public PacketConsistPart(long consistId, int car, String name, double value) {
        this.consistId = consistId;
        this.car = car;
        this.name = name;
        this.value = value;
    }

    @Override
    protected void write(RtePacketWriter sender) {
        sender.writeLong(consistId);
        sender.writeInt(car);
        sender.writeString(name);
        sender.writeDouble(value);
    }

    @Override
    protected void handleServer(MinecraftServer server, ServerPlayer player) {
        if (player == null || !PartRules.validName(name) || !PartRules.validValue(value)) {
            return;
        }
        server.execute(() -> {
            if (FreeConsistDrivers.drivenBy(player) != consistId) {
                return;
            }
            FreeConsistService.edit(cn.jstxjf_.rte.compat.McCompat.serverLevel(player), context -> {
                final ConsistWorld.FreeConsist consist = context.world().find(consistId);
                if (consist == null) {
                    return;
                }
                for (int i = 0; i < consist.cars().size(); i++) {
                    if (car == ALL_CARS || car == i) {
                        PartRules.apply(consist.cars().get(i).parts(), name, value);
                    }
                }
            }, false);
        });
    }
}
