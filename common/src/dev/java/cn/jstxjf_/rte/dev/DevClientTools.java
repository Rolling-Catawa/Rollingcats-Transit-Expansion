package cn.jstxjf_.rte.dev;

import cn.jstxjf_.rte.ClientConfig;
import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.test.RteSelfTest;
import net.minecraft.client.Minecraft;

import java.nio.file.Files;
import java.nio.file.Path;

final class DevClientTools {

    private static final Path AUTOTEST_COMMANDS = Path.of("autotest_cmd.txt");
    private static final boolean AUTOTEST = Boolean.getBoolean("rte.autotest");

    private static long nextSelfTestMillis;
    private static int selfTestRuns;

    private DevClientTools() {
    }

    static void tick() {
        final Minecraft client = Minecraft.getInstance();
        tickSelfTest(client);
        if (AUTOTEST) {
            runAutotestCommands(client);
        }
    }

    private static void tickSelfTest(Minecraft client) {
        if (!ClientConfig.enableRenderDiagnostics) {
            nextSelfTestMillis = 0;
            selfTestRuns = 0;
            return;
        }
        if (client == null || client.player == null || client.level == null) {
            return;
        }
        final long now = System.currentTimeMillis();
        if (nextSelfTestMillis == 0) {
            nextSelfTestMillis = now + 30000;
            return;
        }
        if (now < nextSelfTestMillis || selfTestRuns >= 20) {
            return;
        }
        nextSelfTestMillis = now + 60000;
        selfTestRuns++;
        RteSelfTest.logAll(RteSelfTest.runAll());
    }

    private static void runAutotestCommands(Minecraft client) {
        if (client == null || client.player == null || !Files.exists(AUTOTEST_COMMANDS)) {
            return;
        }
        try {
            for (final String line : Files.readAllLines(AUTOTEST_COMMANDS)) {
                if (line.startsWith("cmd ")) {
                    //#if MC>=11903
                    client.player.connection.sendCommand(line.substring(4).trim());
                    //#else
                    //$$ client.player.commandUnsigned(line.substring(4).trim());
                    //#endif
                }
            }
            Files.delete(AUTOTEST_COMMANDS);
        } catch (Exception e) {
            RTE.LOGGER.warn("[DevTools] autotest command file failed", e);
        }
    }
}
