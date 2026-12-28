package cn.jstxjf_.rte.network;

import cn.jstxjf_.rte.physics.HandleState;
import cn.jstxjf_.rte.bridge.network.RtePacket;
import cn.jstxjf_.rte.bridge.network.RtePacketReader;
import cn.jstxjf_.rte.bridge.network.RtePacketWriter;
import cn.jstxjf_.rte.consist.ConsistWorld;
import cn.jstxjf_.rte.consist.SwitchStates;
import cn.jstxjf_.rte.consist.TrackLocation;
import cn.jstxjf_.rte.data.FreeConsistDrivers;
import cn.jstxjf_.rte.data.FreeConsistService;
import cn.jstxjf_.rte.data.FreeConsistSpawner;
import cn.jstxjf_.rte.physics.Reverser;
import cn.jstxjf_.rte.physics.TrainDynamics;
import cn.jstxjf_.rte.render.FreeConsistDriving;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.mtr.core.data.Position;
import org.mtr.core.data.Siding;
import org.mtr.core.tool.Vector;
import org.mtr.mod.item.ItemDriverKey;

import java.util.List;

public class PacketConsistControl extends RtePacket {

    public static final int NOTCH = 0;
    public static final int BRANCH = 1;
    public static final int REVERSER = 2;
    public static final int LEAVE = 3;
    public static final int DRIVING = 4;
    public static final int REQUEST_DRIVE = 5;
    public static final int UNCOUPLE = 6;
    public static final int REMOVE = 7;
    public static final int SPAWN = 8;
    public static final int ABOARD = 9;
    public static final int POWER = cn.jstxjf_.rte.physics.HandleControl.POWER;
    public static final int BRAKE = cn.jstxjf_.rte.physics.HandleControl.BRAKE;
    public static final int HANDLE_MODE = cn.jstxjf_.rte.physics.HandleControl.HANDLE_MODE;
    public static final int HANDLE_SYNC = 13;

    private static final double REACH = 12;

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
            switch (mode) {
                case LEAVE -> FreeConsistDrivers.leave(player);
                case SPAWN -> spawn(player);
                case ABOARD -> FreeConsistDrivers.aboard(player, consistId);
                case REQUEST_DRIVE, UNCOUPLE, REMOVE -> manage(server, player);
                default -> control(server, player);
            }
        });
    }

    private void spawn(ServerPlayer player) {
        if (!player.hasPermissions(2) && !player.mayBuild()) {
            cn.jstxjf_.rte.util.RailEditPermission.logRejected("PacketConsistControl spawn", player);
            return;
        }
        final ServerLevel level = cn.jstxjf_.rte.compat.McCompat.serverLevel(player);
        final Siding siding = FreeConsistSpawner.siding(level, consistId);
        if (siding == null) {
            return;
        }
        final Position middle = siding.getMidPosition();
        FreeConsistSpawner.spawn(player, level, siding, middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5);
    }

    private void manage(MinecraftServer server, ServerPlayer player) {
        if (!holdsDriverKey(player)) {
            tell(server, player, "gui.rte.consist.need_key");
            return;
        }
        FreeConsistService.edit(cn.jstxjf_.rte.compat.McCompat.serverLevel(player), context -> {
            final ConsistWorld.FreeConsist consist = context.world().find(consistId);
            if (consist == null || !within(context, consist, player)) {
                return;
            }
            switch (mode) {
                case REQUEST_DRIVE -> server.execute(() -> {
                    if (FreeConsistDrivers.drivenBy(player) == consistId) {
                        FreeConsistDrivers.leave(player);
                    } else {
                        FreeConsistDrivers.drive(player, consistId, value, consist.handle());
                    }
                });
                case UNCOUPLE -> {
                    final ConsistWorld.FreeConsist cut = context.world().uncouple(consistId, value);
                    if (cut != null) {
                        server.execute(() -> player.displayClientMessage(Component.translatable("commands.rte.consist.uncoupled", consistId, cut.id()), true));
                    } else {
                        tell(server, player, "gui.rte.consist.uncouple_failed");
                    }
                }
                case REMOVE -> {
                    context.world().remove(consistId);
                    server.execute(() -> player.displayClientMessage(Component.translatable("commands.rte.consist.removed", consistId), true));
                }
                default -> {
                }
            }
        });
    }

    private void control(MinecraftServer server, ServerPlayer player) {
        if (FreeConsistDrivers.drivenBy(player) != consistId) {
            return;
        }
        final int cabEnd = FreeConsistDrivers.cabEnd(player);
        FreeConsistService.edit(cn.jstxjf_.rte.compat.McCompat.serverLevel(player), context -> {
            final ConsistWorld.FreeConsist consist = context.world().find(consistId);
            if (consist == null) {
                server.execute(() -> FreeConsistDrivers.leave(player));
                return;
            }
            switch (mode) {
                case NOTCH -> applyNotch(consist, value);
                case POWER, BRAKE, HANDLE_MODE -> {
                    final HandleState next = cn.jstxjf_.rte.physics.HandleControl.apply(consist.handle(), mode, value, consist.speed());
                    if (mode == HANDLE_MODE && (value != 0) != next.expert()) {
                        tell(server, player, "gui.rte.consist.mode_moving");
                    }
                    consist.setHandle(next);
                    if (mode == HANDLE_MODE) {
                        final int encoded = HandleState.encode(cabEnd, next);
                        server.execute(() -> cn.jstxjf_.rte.bridge.network.RteNetwork.sendToPlayer(player,
                            new PacketConsistControl(HANDLE_SYNC, consistId, encoded)));
                    }
                }
                case REVERSER -> {
                    if (Reverser.canChange(consist.speed())) {
                        final int cabReverser = consist.direction() * cabEnd;
                        consist.setDirection(nextReverser(cabReverser) * cabEnd);
                    } else {
                        tell(server, player, "gui.rte.reverser.moving");
                    }
                }
                case BRANCH -> throwAhead(context, consist, value, server, player);
                default -> {
                }
            }
        }, mode != POWER && mode != BRAKE && mode != HANDLE_MODE);
    }

    public static int nextReverser(int cabReverser) {
        return cabReverser > 0 ? 0 : cabReverser == 0 ? -1 : 1;
    }

    private static boolean holdsDriverKey(ServerPlayer player) {
        return isDriverKey(player.getMainHandItem().getItem()) || isDriverKey(player.getOffhandItem().getItem());
    }

    public static boolean isDriverKey(Object item) {
        return item instanceof ItemDriverKey key && key.canDrive;
    }

    private static boolean within(FreeConsistService.Context context, ConsistWorld.FreeConsist consist, ServerPlayer player) {
        final TrackLocation lead = FreeConsistService.lead(context.graph(), consist);
        if (lead == null) {
            return false;
        }
        final Vector point = context.graph().position(lead.segment(), lead.offset());
        final double dx = point.x() - player.getX();
        final double dy = point.y() - player.getY();
        final double dz = point.z() - player.getZ();
        return Math.sqrt(dx * dx + dy * dy + dz * dz) <= consist.length() + REACH;
    }

    @Override
    protected void handleClient() {
        if (mode == HANDLE_SYNC) {
            FreeConsistDriving.syncHandle(consistId, HandleState.decode(value));
        }
        if (mode == DRIVING) {
            FreeConsistDriving.setDriving(consistId, HandleState.cabEnd(value), HandleState.decode(value));
        }
    }



    public static void applyNotch(ConsistWorld.FreeConsist consist, int notch) {
        final int clamped = Math.max(TrainDynamics.EMERGENCY, Math.min(TrainDynamics.MAX_POWER_NOTCH, notch));
        final double power = clamped > 0 ? clamped / (double) TrainDynamics.MAX_POWER_NOTCH : 0;
        final double brake = clamped >= 0 ? 0 : clamped <= TrainDynamics.EMERGENCY ? consist.traits().emergencyBrake()
            : consist.traits().serviceBrake() * -clamped / TrainDynamics.MAX_BRAKE_NOTCH;
        consist.setHandle(HandleState.fromLegacy(power, brake, consist.traits().serviceBrake(), consist.traits().emergencyBrake())
            .withExpert(consist.handle().expert()));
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
