package cn.jstxjf_.rte.network;

import cn.jstxjf_.rte.bridge.network.RtePacket;
import cn.jstxjf_.rte.bridge.network.RtePacketReader;
import cn.jstxjf_.rte.bridge.network.RtePacketWriter;

import cn.jstxjf_.rte.data.MsdBridge;
import cn.jstxjf_.rte.data.RigidCatenaryLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public class PacketPlanCatenary extends RtePacket {

    private final String typeName;
    private final List<long[]> placements;
    private final List<double[]> offsets;
    private final List<String> blockIds;
    private final List<Integer> facings;
    private final List<Double> rotations;
    private final List<long[]> links;
    private final List<RigidCatenaryLayout.Part> structure;

    public PacketPlanCatenary(RtePacketReader receiver) {
        typeName = receiver.readString();
        final int nodeCount = receiver.readInt();
        placements = new ArrayList<>(nodeCount);
        offsets = new ArrayList<>(nodeCount);
        blockIds = new ArrayList<>(nodeCount);
        facings = new ArrayList<>(nodeCount);
        rotations = new ArrayList<>(nodeCount);
        for (int i = 0; i < nodeCount; i++) {
            placements.add(new long[]{receiver.readLong()});
            offsets.add(new double[]{receiver.readDouble(), receiver.readDouble(), receiver.readDouble()});
            blockIds.add(receiver.readString());
            facings.add(receiver.readInt());
            rotations.add(receiver.readDouble());
        }
        final int linkCount = receiver.readInt();
        links = new ArrayList<>(linkCount);
        for (int i = 0; i < linkCount; i++) {
            links.add(new long[]{receiver.readLong(), receiver.readLong()});
        }
        final int partCount = receiver.readInt();
        structure = new ArrayList<>();
        for (int i = 0; i < partCount; i++) {
            final BlockPos pos = BlockPos.of(receiver.readLong());
            structure.add(new RigidCatenaryLayout.Part(pos.getX(), pos.getY(), pos.getZ(), receiver.readString(), receiver.readInt(), receiver.readInt() != 0));
        }
    }

    public PacketPlanCatenary(String typeName, List<long[]> placements, List<double[]> offsets,
                              List<String> blockIds, List<Integer> facings, List<Double> rotations,
                              List<long[]> links, List<RigidCatenaryLayout.Part> structure) {
        this.typeName = typeName;
        this.placements = placements;
        this.offsets = offsets;
        this.blockIds = blockIds;
        this.facings = facings;
        this.rotations = rotations;
        this.links = links;
        this.structure = structure;
    }

    @Override
    protected void write(RtePacketWriter sender) {
        sender.writeString(typeName);
        sender.writeInt(placements.size());
        for (int i = 0; i < placements.size(); i++) {
            sender.writeLong(placements.get(i)[0]);
            final double[] offset = offsets.get(i);
            sender.writeDouble(offset[0]);
            sender.writeDouble(offset[1]);
            sender.writeDouble(offset[2]);
            sender.writeString(blockIds.get(i));
            sender.writeInt(facings.get(i));
            sender.writeDouble(rotations.get(i));
        }
        sender.writeInt(links.size());
        for (final long[] link : links) {
            sender.writeLong(link[0]);
            sender.writeLong(link[1]);
        }
        sender.writeInt(structure.size());
        for (final RigidCatenaryLayout.Part part : structure) {
            sender.writeLong(BlockPos.asLong(part.x(), part.y(), part.z()));
            sender.writeString(part.block());
            sender.writeInt(part.facing());
            sender.writeInt(part.column() ? 1 : 0);
        }
    }

    @Override
    protected void handleServer(MinecraftServer server, ServerPlayer player) {
        server.execute(() -> {
            if (player == null || !MsdBridge.isLoaded()) {
                return;
            }
            if (!cn.jstxjf_.rte.util.RailEditPermission.allowedAll(player, placements)
                    || !cn.jstxjf_.rte.util.RailEditPermission.allowedAll(player, structure.stream()
                        .map(part -> new long[]{BlockPos.asLong(part.x(), part.y(), part.z())}).toList())) {
                cn.jstxjf_.rte.util.RailEditPermission.logRejected("PacketPlanCatenary", player);
                return;
            }
            final net.minecraft.server.level.ServerLevel level = cn.jstxjf_.rte.compat.McCompat.serverLevel(player);
            MsdBridge.serverPlacePlanned(level, placements, offsets, blockIds, facings, rotations, links, typeName);
            MsdBridge.serverPlaceStructure(level, structure);
        });
    }

    public static void sendPlanC2S(String typeName, List<long[]> placements, List<double[]> offsets,
                                   List<String> blockIds, List<Integer> facings, List<Double> rotations,
                              List<long[]> links, List<RigidCatenaryLayout.Part> structure) {
        cn.jstxjf_.rte.bridge.network.RteClientNetwork.sendToServer(new PacketPlanCatenary(typeName, placements, offsets, blockIds, facings, rotations, links, structure));
    }
}
