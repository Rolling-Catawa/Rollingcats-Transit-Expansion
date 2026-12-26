package cn.jstxjf_.rte.network;

import cn.jstxjf_.rte.bridge.network.RtePacket;
import cn.jstxjf_.rte.bridge.network.RtePacketReader;
import cn.jstxjf_.rte.bridge.network.RtePacketWriter;

import java.util.ArrayList;
import java.util.List;

public class PacketRemoveClientRails extends RtePacket {

    private static final int MAX_RAILS = 16;

    private final List<String> railIds;

    public PacketRemoveClientRails(List<String> railIds) {
        this.railIds = railIds.subList(0, Math.min(MAX_RAILS, railIds.size()));
    }

    public PacketRemoveClientRails(RtePacketReader reader) {
        final int count = Math.max(0, Math.min(MAX_RAILS, reader.readInt()));
        railIds = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            railIds.add(reader.readString());
        }
    }

    @Override
    protected void write(RtePacketWriter writer) {
        writer.writeInt(railIds.size());
        railIds.forEach(writer::writeString);
    }

    @Override
    protected void handleClient() {
        railIds.forEach(cn.jstxjf_.rte.util.RailRebuildHelper::removeClientRail);
    }
}
