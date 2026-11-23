package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.network.PacketTrainPhysics;
import cn.jstxjf_.rte.physics.TrainPhysicsProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.server.level.ServerLevel;
import org.mtr.core.data.Siding;
import org.mtr.core.simulation.Simulator;
import org.mtr.mapping.registry.CommandBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TrainPhysicsCommand {

    private TrainPhysicsCommand() {
    }

    public static void register(CommandBuilder<?> commandBuilder) {
        commandBuilder.then("trainphysics", physicsBuilder -> physicsBuilder.then("depot", StringArgumentType.string(), depotBuilder ->
            depotBuilder.then("siding", StringArgumentType.string(), sidingBuilder -> {
                sidingBuilder.then("show", showBuilder -> showBuilder.executes(TrainPhysicsCommand::show));
                sidingBuilder.then("reset", resetBuilder -> resetBuilder.executes(TrainPhysicsCommand::reset));
                sidingBuilder.then("set", setBuilder -> setBuilder.then("key", StringArgumentType.word(), keyBuilder ->
                    keyBuilder.then("value", StringArgumentType.word(), valueBuilder -> valueBuilder.executes(TrainPhysicsCommand::set))));
            })));
    }

    private static int show(CommandBuilder.ContextHandler context) {
        final Siding siding = find(context);
        if (siding == null) {
            return 0;
        }
        context.sendSuccess("commands.rte.trainphysics.show", false, label(siding), TrainPhysicsStore.get(siding.getId()).describe());
        return 1;
    }

    private static int reset(CommandBuilder.ContextHandler context) {
        final Siding siding = find(context);
        if (siding == null) {
            return 0;
        }
        store(context, siding, TrainPhysicsProfile.AUTO);
        context.sendSuccess("commands.rte.trainphysics.reset", true, label(siding));
        return 1;
    }

    private static int set(CommandBuilder.ContextHandler context) {
        final Siding siding = find(context);
        if (siding == null) {
            return 0;
        }
        final String key = context.getString("key");
        final String value = context.getString("value");
        final TrainPhysicsProfile changed = TrainPhysicsStore.get(siding.getId()).with(key, value);
        if (changed == null) {
            context.sendFailure("commands.rte.trainphysics.invalid", key, value, String.join(", ", TrainPhysicsProfile.KEYS));
            return 0;
        }
        store(context, siding, changed);
        context.sendSuccess("commands.rte.trainphysics.show", true, label(siding), changed.describe());
        return 1;
    }

    private static void store(CommandBuilder.ContextHandler context, Siding siding, TrainPhysicsProfile profile) {
        TrainPhysicsStore.set(siding.getId(), profile);
        TrainPhysicsStore.save();
        if (context.getWorld().data instanceof ServerLevel level) {
            PacketTrainPhysics.broadcast(level.getServer());
        }
    }

    private static Siding find(CommandBuilder.ContextHandler context) {
        final String depot = context.getString("depot");
        final String sidingName = context.getString("siding");
        Simulator simulator = null;
        try {
            if (context.getWorld().data instanceof ServerLevel level) {
                simulator = cn.jstxjf_.rte.bridge.MtrBridge.simulator(level);
            }
        } catch (Exception ignored) {
            simulator = null;
        }
        if (simulator == null) {
            context.sendFailure("commands.rte.trainphysics.not_found", depot, sidingName);
            return null;
        }
        final List<Siding> matches = new ArrayList<>();
        for (final Siding siding : new ArrayList<>(simulator.sidings)) {
            if (siding.area != null && nameMatches(siding.area.getName(), depot) && nameMatches(siding.getName(), sidingName)) {
                matches.add(siding);
            }
        }
        if (matches.size() != 1) {
            context.sendFailure(matches.isEmpty() ? "commands.rte.trainphysics.not_found" : "commands.rte.trainphysics.ambiguous", depot, sidingName);
            return null;
        }
        return matches.get(0);
    }

    private static boolean nameMatches(String name, String query) {
        if (name == null) {
            return false;
        }
        final String wanted = query.trim().toLowerCase(Locale.ROOT);
        if (name.trim().toLowerCase(Locale.ROOT).equals(wanted)) {
            return true;
        }
        for (final String part : name.split("\\|")) {
            if (part.trim().toLowerCase(Locale.ROOT).equals(wanted)) {
                return true;
            }
        }
        return false;
    }

    private static String label(Siding siding) {
        return (siding.area == null ? "" : siding.area.getName().split("\\|")[0]) + " / " + siding.getName().split("\\|")[0];
    }
}
