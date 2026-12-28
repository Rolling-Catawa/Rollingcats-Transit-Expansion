package cn.jstxjf_.rte.network;

import cn.jstxjf_.rte.bridge.network.RtePacket;
import cn.jstxjf_.rte.bridge.network.RtePacketReader;
import cn.jstxjf_.rte.bridge.network.RtePacketWriter;
import cn.jstxjf_.rte.render.SwitchArrowClient;

public class PacketSwitchView extends RtePacket {

    private final String dimension;
    private final String json;

    public PacketSwitchView(RtePacketReader receiver) {
        dimension = receiver.readString();
        json = receiver.readString();
    }

    public PacketSwitchView(String dimension, String json) {
        this.dimension = dimension;
        this.json = json;
    }

    @Override
    protected void write(RtePacketWriter sender) {
        sender.writeString(dimension);
        sender.writeString(json);
    }

    @Override
    protected void handleClient() {
        SwitchArrowClient.update(dimension, json);
    }
}
