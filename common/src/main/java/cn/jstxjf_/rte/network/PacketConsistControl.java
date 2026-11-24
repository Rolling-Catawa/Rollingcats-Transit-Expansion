package cn.jstxjf_.rte.network;

import cn.jstxjf_.rte.bridge.network.RtePacket;
import cn.jstxjf_.rte.bridge.network.RtePacketReader;
import cn.jstxjf_.rte.bridge.network.RtePacketWriter;
import cn.jstxjf_.rte.consist.ConsistWorld;
import cn.jstxjf_.rte.consist.SwitchStates;
import cn.jstxjf_.rte.data.FreeConsistDrivers;
import cn.jstxjf_.rte.data.FreeConsistService;
import cn.jstxjf_.rte.physics.Reverser;
import cn.jstxjf_.rte.physics.TrainDynamics;
import cn.jstxjf_.rte.render.FreeConsistDriving;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public class PacketConsistControl extends RtePacket {

    public static final int NOTCH = 0;
    public static final int BRANCH = 1;
    public static final int REVERSER = 2;
    public static final int LEAVE = 3;
    public static final int DRIVING = 4;

    private final int mode;
    private final long consistId;
    private final int value;

    public PacketConsistControl(RtePacketReader receiver) {
        mode = receiver.readInt();
        consistId = receiver.readLong();
        value = receiver.readInt();
    }

    public PacketConsistControl(int mode, long consistId, int value) {
        this.mode = mode;
        this.consistId = consistId;
        this.value = value;
    }

    @Override
    protected void write(RtePacketWriter sender) {
        sender.writeInt(mode);
        sender.writeLong(consistId);
        sender.writeInt(value);
    }

    @Override
    protected void handleServer(MinecraftServer server, ServerPlayer player) {
        if (player == null) {
            return;
        }
        server.execute(() -> {
            if (mode == LEAVE) {
                FreeConsistDrivers.leave(player);
                return;
            }
            if (FreeConsistDrivers.drivenBy(player) != consistId) {
                return;
            }
            FreeConsistService.edit(cn.jstxjf_.rte.compat.McCompat.serverLevel(player), context -> {
                final ConsistWorld.FreeConsist consist = context.world().find(consistId);
                if (consist == null) {
                    server.execute(() -> FreeConsistDrivers.leave(player));
                    return;
                }
                switch (mode) {
                    case NOTCH -> applyNotch(consist, value);
                    case REVERSER -> {
                        if (Reverser.canChange(consist.speed())) {
                            consist.setDirection(consist.direction() > 0 ? 0 : consist.direction() == 0 ? -1 : 1);
                        } else {
                            tell(server, player, "gui.rte.reverser.moving");
                        }
                    }
                    case BRANCH -> throwAhead(context, consist, value, server, player);
                    default -> {
                    }
                }
            });
        });
    }

    @Override
    protected void handleClient() {
        if (mode == DRIVING) {
            FreeConsistDriving.setDriving(consistId);
        }
    }

    public static void applyNotch(ConsistWorld.FreeConsist consist, int notch) {
        final int clamped = Math.max(TrainDynamics.EMERGENCY, Math.min(TrainDynamics.MAX_POWER_NOTCH, notch));
        consist.setPower(clamped > 0 ? clamped / (double) TrainDynamics.MAX_POWER_NOTCH : 0);
        consist.setBrake(clamped >= 0 ? 0 : clamped <= TrainDynamics.EMERGENCY ? consist.traits().emergencyBrake()
            : consist.traits().serviceBrake() * -clamped / TrainDynamics.MAX_BRAKE_NOTCH);
    }

    private static void throwAhead(FreeConsistService.Context context, ConsistWorld.FreeConsist consist, int step, MinecraftServer server, ServerPlayer player) {
        final SwitchStates.Approach approach = FreeConsistService.junctionAhead(context.graph(), consist);
        if (approach == null) {
            return;
        }
        final List<SwitchStates.Branch> branches = context.graph().branches(approach);
        final int current = branches.indexOf(context.switches().select(approach, branches));
        final int target = Math.max(0, Math.min(branches.size() - 1, current + Integer.signum(step)));
        if (target == current) {
            return;
        }
        if (!context.switches().set(approach, branches.get(target).link().segment(), branches, cn.jstxjf_.rte.data.FreeConsistCommand.occupied(context, approach, branches))) {
            tell(server, player, "commands.rte.switch.occupied");
        } else {
            server.execute(() -> FreeConsistService.syncSwitches(cn.jstxjf_.rte.compat.McCompat.serverLevel(player), null));
        }
    }

    private static void tell(MinecraftServer server, ServerPlayer player, String key) {
        server.execute(() -> player.displayClientMessage(Component.translatable(key), true));
    }
}
