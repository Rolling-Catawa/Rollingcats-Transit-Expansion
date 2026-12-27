package cn.jstxjf_.rte.dev;

import cn.jstxjf_.rte.DevExtensions;
import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.test.RteSelfTest;
import cn.jstxjf_.test.TestResult;
import org.mtr.core.simulation.Simulator;
import org.mtr.mapping.registry.CommandBuilder;

import java.util.List;
import java.util.function.Function;

public final class DevTools implements DevExtensions.Hooks {

    @Override
    public void registerRteCommands(CommandBuilder<?> commandBuilder) {
        commandBuilder.then("selftest", testBuilder -> testBuilder.executes(context -> {
            final List<TestResult> results = RteSelfTest.runAll();
            RteSelfTest.logAll(results);
            for (final TestResult result : results) {
                context.sendSuccess("commands.rte.selftest.line", false, result.toString());
            }
            context.sendSuccess("commands.rte.selftest.done", true, RteSelfTest.summarise(results));
            return 1;
        }));
        commandBuilder.then("testnet", testBuilder -> {
            testBuilder.then("build", buildBuilder -> buildBuilder.executes(context -> {
                cn.jstxjf_.rte.RTEConfig.crossingInterlock = true;
                cn.jstxjf_.rte.RTEConfig.save();
                return runOnSimulator(context, TestNetwork::build);
            }));
            testBuilder.then("deploy", deployBuilder -> deployBuilder.executes(context -> runOnSimulator(context, TestNetwork::deploy)));
            testBuilder.then("physics", physicsBuilder -> physicsBuilder.executes(context -> runOnSimulator(context, PhysicsProbe::run)));
            testBuilder.then("graph", graphBuilder -> graphBuilder.executes(context -> runOnSimulator(context, GraphProbe::run)));
            testBuilder.then("release", releaseBuilder -> {
                releaseBuilder.then("prepare", builder -> builder.executes(context -> ReleaseProbe.run(context, false)));
                releaseBuilder.then("check", builder -> builder.executes(context -> ReleaseProbe.run(context, true)));
            });
        });
    }

    @Override
    public void clientTick() {
        DevClientTools.tick();
    }

    private static int runOnSimulator(CommandBuilder.ContextHandler context, Function<Simulator, String> action) {
        try {
            final Simulator simulator = cn.jstxjf_.rte.bridge.MtrBridge.simulator((net.minecraft.server.level.ServerLevel) context.getWorld().data);
            if (simulator == null) {
                return 0;
            }
            simulator.run(() -> {
                try {
                    RTE.LOGGER.info("[TestNetwork] {}", action.apply(simulator));
                } catch (Exception e) {
                    RTE.LOGGER.warn("[TestNetwork] failed", e);
                }
            });
            return 1;
        } catch (Exception e) {
            RTE.LOGGER.warn("[TestNetwork] failed", e);
            return 0;
        }
    }
}
