package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.physics.HandleState;
import cn.jstxjf_.rte.consist.ConsistWorld;
import cn.jstxjf_.rte.consist.MtrTrackGraph;
import cn.jstxjf_.rte.consist.SwitchStates;
import cn.jstxjf_.rte.consist.TrackWalker;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.mtr.core.data.Position;
import org.mtr.core.data.Siding;
import org.mtr.mapping.registry.CommandBuilder;

import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

public final class FreeConsistCommand {

    private static final double SWITCH_RANGE = 12;
    private static final double SWITCH_CLEARANCE = 2;

    private FreeConsistCommand() {
    }

    public static void register(CommandBuilder<?> commandBuilder) {
        commandBuilder.then("consist", consistBuilder -> {
            consistBuilder.then("spawn", spawnBuilder -> spawnBuilder.then("depot", StringArgumentType.string(), depotBuilder ->
                depotBuilder.then("siding", StringArgumentType.string(), sidingBuilder -> sidingBuilder.executes(FreeConsistCommand::spawn))));
            consistBuilder.then("list", listBuilder -> listBuilder.executes(context -> run(context, (player, consistContext) -> {
                final List<ConsistWorld.FreeConsist> consists = consistContext.world().consists();
                tell(player, "commands.rte.consist.list", consists.size());
                for (final ConsistWorld.FreeConsist consist : consists) {
                    final org.mtr.core.tool.Vector head = consistContext.graph().position(consist.front().segment(), consist.front().offset());
                    tell(player, "commands.rte.consist.entry", consist.id(), consist.cars().size(), Math.round(consist.speed() * 3.6), direction(consist.direction()),
                        Math.round(head.x()) + " " + Math.round(head.y()) + " " + Math.round(head.z()));
                }
            })));
            consistBuilder.then("uncouple", uncoupleBuilder -> uncoupleBuilder.then("id", LongArgumentType.longArg(1), idBuilder ->
                idBuilder.then("index", IntegerArgumentType.integer(1), indexBuilder -> indexBuilder.executes(context -> {
                    final long id = context.getLong("id");
                    final int index = context.getInteger("index");
                    return run(context, (player, consistContext) -> {
                        final ConsistWorld.FreeConsist cut = consistContext.world().uncouple(id, index);
                        tell(player, cut == null ? "commands.rte.consist.uncouple_failed" : "commands.rte.consist.uncoupled", id, cut == null ? 0 : cut.id());
                    });
                }))));
            consistBuilder.then("power", powerBuilder -> powerBuilder.then("id", LongArgumentType.longArg(1), idBuilder ->
                idBuilder.then("share", DoubleArgumentType.doubleArg(0, 1), shareBuilder -> shareBuilder.executes(context -> {
                    final long id = context.getLong("id");
                    final double share = context.getDouble("share");
                    return control(context, id, consist -> consist.setHandle(HandleState.fromLegacy(share, 0, consist.traits().serviceBrake(), consist.traits().emergencyBrake())
                        .withExpert(consist.handle().expert())));
                }))));
            consistBuilder.then("brake", brakeBuilder -> brakeBuilder.then("id", LongArgumentType.longArg(1), idBuilder ->
                idBuilder.then("share", DoubleArgumentType.doubleArg(0, 1.4), shareBuilder -> shareBuilder.executes(context -> {
                    final long id = context.getLong("id");
                    final double share = context.getDouble("share");
                    return control(context, id, consist -> consist.setHandle(HandleState.fromLegacy(0, share > 1 ? consist.traits().emergencyBrake() : consist.traits().serviceBrake() * share,
                        consist.traits().serviceBrake(), consist.traits().emergencyBrake()).withExpert(consist.handle().expert())));
                }))));
            consistBuilder.then("direction", directionBuilder -> directionBuilder.then("id", LongArgumentType.longArg(1), idBuilder ->
                idBuilder.then("value", StringArgumentType.word(), valueBuilder -> valueBuilder.executes(context -> {
                    final long id = context.getLong("id");
                    final String value = context.getString("value").toLowerCase(Locale.ROOT);
                    final int direction = value.startsWith("r") ? -1 : value.startsWith("n") ? 0 : 1;
                    return control(context, id, consist -> {
                        if (Math.abs(consist.speed()) < 0.1) {
                            consist.setDirection(direction);
                        }
                    });
                }))));
            consistBuilder.then("drive", driveBuilder -> driveBuilder.then("id", LongArgumentType.longArg(1), idBuilder -> idBuilder.executes(context -> {
                final long id = context.getLong("id");
                return run(context, (player, consistContext) -> {
                    final ConsistWorld.FreeConsist consist = consistContext.world().find(id);
                    if (consist == null) {
                        tell(player, "commands.rte.consist.not_found", id);
                        return;
                    }
                    final HandleState handle = consist.handle();
                    player.getServer().execute(() -> FreeConsistDrivers.drive(player, id, 1, handle));
                    tell(player, "commands.rte.consist.driving", id);
                });
            })));
            consistBuilder.then("leave", leaveBuilder -> leaveBuilder.executes(context -> {
                if (context.getServerPlayer() == null) {
                    return 0;
                }
                FreeConsistDrivers.leave(context.getServerPlayer().data);
                return 1;
            }));
            consistBuilder.then("remove", removeBuilder -> removeBuilder.then("id", LongArgumentType.longArg(1), idBuilder -> idBuilder.executes(context -> {
                final long id = context.getLong("id");
                return run(context, (player, consistContext) -> tell(player, consistContext.world().remove(id) ? "commands.rte.consist.removed" : "commands.rte.consist.not_found", id));
            })));
            consistBuilder.then("part", partBuilder -> partBuilder.then("id", LongArgumentType.longArg(1), idBuilder ->
                idBuilder.then("car", IntegerArgumentType.integer(0), carBuilder ->
                    carBuilder.then("name", StringArgumentType.string(), nameBuilder ->
                        nameBuilder.then("value", DoubleArgumentType.doubleArg(0, cn.jstxjf_.rte.consist.PartRules.MAX_VALUE), valueBuilder -> valueBuilder.executes(context -> {
                            final long id = context.getLong("id");
                            final int car = context.getInteger("car");
                            final String name = context.getString("name");
                            final double value = context.getDouble("value");
                            if (!cn.jstxjf_.rte.consist.PartRules.validName(name)) {
                                return 0;
                            }
                            return run(context, (player, consistContext) -> {
                                final ConsistWorld.FreeConsist consist = consistContext.world().find(id);
                                if (consist == null) {
                                    tell(player, "commands.rte.consist.not_found", id);
                                    return;
                                }
                                for (int i = 0; i < consist.cars().size(); i++) {
                                    if (car == 0 || car - 1 == i) {
                                        cn.jstxjf_.rte.consist.PartRules.apply(consist.cars().get(i).parts(), name, value);
                                    }
                                }
                            });
                        }))))));
        });
        commandBuilder.then("switch", switchBuilder -> switchBuilder.then("side", StringArgumentType.word(), sideBuilder -> sideBuilder.executes(FreeConsistCommand::throwSwitch)));
    }

    private static int spawn(CommandBuilder.ContextHandler context) {
        final Siding siding = TrainPhysicsCommand.find(context);
        if (siding == null || !(context.getWorld().data instanceof ServerLevel level) || context.getServerPlayer() == null) {
            return 0;
        }
        final ServerPlayer player = context.getServerPlayer().data;
        return FreeConsistSpawner.spawn(player, level, siding, player.getX(), player.getY(), player.getZ()) ? 1 : 0;
    }

    private static int throwSwitch(CommandBuilder.ContextHandler context) {
        final String side = context.getString("side").toLowerCase(Locale.ROOT);
        return run(context, (player, consistContext) -> {
            final MtrTrackGraph graph = consistContext.graph();
            final Position node = graph.nearestJunction(player.getX(), player.getY(), player.getZ(), SWITCH_RANGE);
            if (node == null) {
                tell(player, "commands.rte.switch.none");
                return;
            }
            for (final SwitchStates.Approach approach : graph.approachesWithChoice(node)) {
                final List<SwitchStates.Branch> branches = graph.branches(approach);
                final boolean occupied = occupied(consistContext, approach, branches);
                final String result;
                if ("cycle".equals(side)) {
                    result = consistContext.switches().cycle(approach, branches, occupied);
                } else {
                    String chosen = null;
                    for (final SwitchStates.Branch branch : branches) {
                        if (branch.side().name().toLowerCase(Locale.ROOT).equals(side)) {
                            chosen = branch.link().segment();
                        }
                    }
                    result = chosen != null && consistContext.switches().set(approach, chosen, branches, occupied) ? chosen : null;
                }
                if (occupied) {
                    tell(player, "commands.rte.switch.occupied");
                    return;
                }
                if (result == null) {
                    tell(player, "commands.rte.switch.no_branch", side);
                    return;
                }
                final SwitchStates.Branch selected = consistContext.switches().select(approach, branches);
                FreeConsistService.syncSwitches(cn.jstxjf_.rte.compat.McCompat.serverLevel(player), null);
                tell(player, "commands.rte.switch.set", node.getX() + " " + node.getY() + " " + node.getZ(), selected.side().name().toLowerCase(Locale.ROOT));
            }
        });
    }

    public static boolean occupied(FreeConsistService.Context context, SwitchStates.Approach approach, List<SwitchStates.Branch> branches) {
        final MtrTrackGraph graph = context.graph();
        for (final ConsistWorld.FreeConsist consist : context.world().consists()) {
            for (final TrackWalker.Span span : TrackWalker.spans(graph, consist.front(), consist.length())) {
                if (span.segment().equals(approach.segment()) && (approach.atEnd() ? span.to() >= graph.length(span.segment()) - SWITCH_CLEARANCE : span.from() <= SWITCH_CLEARANCE)) {
                    return true;
                }
                for (final SwitchStates.Branch branch : branches) {
                    if (span.segment().equals(branch.link().segment()) && (branch.link().enterAtStart() ? span.from() <= SWITCH_CLEARANCE : span.to() >= graph.length(span.segment()) - SWITCH_CLEARANCE)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static int control(CommandBuilder.ContextHandler context, long id, java.util.function.Consumer<ConsistWorld.FreeConsist> action) {
        return run(context, (player, consistContext) -> {
            final ConsistWorld.FreeConsist consist = consistContext.world().find(id);
            if (consist == null) {
                tell(player, "commands.rte.consist.not_found", id);
                return;
            }
            action.accept(consist);
            final HandleState handle = consist.handle();
            player.getServer().execute(() -> FreeConsistDrivers.syncHandle(player.getServer(), id, handle));
            tell(player, "commands.rte.consist.state", id, Math.round(consist.powerShare() * 100), Math.round(consist.brake() * 100) / 100.0, direction(consist.direction()));
        });
    }

    private static int run(CommandBuilder.ContextHandler context, BiConsumer<ServerPlayer, FreeConsistService.Context> action) {
        if (!(context.getWorld().data instanceof ServerLevel level) || context.getServerPlayer() == null) {
            return 0;
        }
        final ServerPlayer player = context.getServerPlayer().data;
        FreeConsistService.edit(level, consistContext -> action.accept(player, consistContext));
        return 1;
    }

    private static void tell(ServerPlayer player, String key, Object... arguments) {
        player.getServer().execute(() -> player.displayClientMessage(Component.translatable(key, arguments), false));
    }

    private static String direction(int direction) {
        return direction > 0 ? "forward" : direction < 0 ? "reverse" : "neutral";
    }
}
