package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.web.core.AuditLog;
import cn.jstxjf_.rte.web.core.DispatchCommand;
import cn.jstxjf_.rte.web.core.WebAuthStore;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public final class AuditService {

    public static final int CAPACITY = 1000;
    private static final String FILE = "audit.log";
    private static final AuditLog LOG = new AuditLog(CAPACITY);

    private AuditService() {
    }

    public static void record(WebAuthStore.Session session, DispatchCommand command, DispatchService.Outcome outcome) {
        final AuditLog.Entry entry = new AuditLog.Entry(System.currentTimeMillis(), session.uuid(), session.name(), command.action().key(), command.dimension(),
            command.target(), command.detail(), outcome.success(), outcome.result());
        LOG.add(entry);
        WebStorage.append(FILE, AuditLog.toJsonLine(entry));
        RTE.LOGGER.info("[WebMap] dispatch {} {} {} by {} -> {}", entry.action(), entry.target(), entry.detail(), entry.player(), entry.result());
        broadcast(entry);
    }

    public static List<AuditLog.Entry> recent(int limit) {
        return LOG.recent(limit);
    }

    static void load() {
        LOG.clear();
        final List<String> lines = WebStorage.readLines(FILE);
        for (int i = Math.max(0, lines.size() - CAPACITY); i < lines.size(); i++) {
            try {
                LOG.add(AuditLog.fromJsonLine(lines.get(i)));
            } catch (Exception ignored) {
            }
        }
    }

    static void clear() {
        LOG.clear();
    }

    private static void broadcast(AuditLog.Entry entry) {
        final MinecraftServer server = WebStorage.server();
        if (server == null || !cn.jstxjf_.rte.RTEConfig.webDispatchBroadcast) {
            return;
        }
        server.execute(() -> {
            final Component message = Component.translatable("message.rte.web.dispatch_broadcast", entry.player(),
                Component.translatable("gui.rte.web.action." + entry.action()), entry.target(), entry.detail(),
                Component.translatable(entry.success() ? "gui.rte.web.result.ok" : "gui.rte.web.result.failed"));
            for (final ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (server.getProfilePermissions(player.getGameProfile()) >= cn.jstxjf_.rte.RTEConfig.webDispatchOpLevel) {
                    player.sendSystemMessage(message);
                }
            }
        });
    }
}
