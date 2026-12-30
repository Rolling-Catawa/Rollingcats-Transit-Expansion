package cn.jstxjf_.rte.gui.imgui;

import cn.jstxjf_.rte.bridge.network.RteClientNetwork;
import cn.jstxjf_.rte.data.ServerOption;
import cn.jstxjf_.rte.network.PacketServerConfig;
import imgui.ImGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.resources.language.I18n;

import java.lang.ref.WeakReference;

public final class ServerConfigPanel {

    private static final String PREFIX = "gui.rte.config.server.";
    private static final ServerOption[] OPTIONS = ServerOption.values();
    private static WeakReference<ServerConfigPanel> receiver = new WeakReference<>(null);
    private ClientPacketListener connection;
    private int[] values;
    private boolean editable;
    private boolean incompatible;
    private long requestedAt;

    public static void receive(boolean mayEdit, int[] received) {
        final ServerConfigPanel panel = receiver.get();
        if (panel != null && panel.connection != null && panel.connection == Minecraft.getInstance().getConnection()) {
            panel.incompatible = received.length != OPTIONS.length;
            panel.values = panel.incompatible ? null : received;
            panel.editable = mayEdit && !panel.incompatible;
        }
    }

    void register(ConfigIndex index) {
        index.page("server", I18n.get("gui.rte.config.client.tab.server"));
        for (final String category : new String[]{"operations", "sync", "map", "terrain"}) {
            index.group(I18n.get(PREFIX + "group." + category));
            for (final ServerOption option : OPTIONS) {
                if (category.equals(group(option))) {
                    final String name = PREFIX + option.key;
                    index.add("rte_config.json", option.key, I18n.get(name), I18n.exists(name + ".description")
                        ? I18n.get(name + ".description") : "", option.name(), false, () -> drawOption(option));
                }
            }
        }
    }

    private static String group(ServerOption option) {
        return switch (option) {
            case RAIL_EXTRAS, AUTO_TANGENT, MANUAL_NOTCH, REALISTIC_DRIVING, CROSSING_INTERLOCK -> "operations";
            case VEHICLE_PATH_SYNC, VEHICLE_MARKER_SYNC, FULL_RAIL_SYNC, NETWORK_DIAGNOSTICS -> "sync";
            case WEB_MAP, WEB_MAP_PUBLIC, WEB_MAP_LOGIN, WEB_MAP_PLAYERS, WEB_DISPATCH_LEVEL, WEB_DISPATCH_BROADCAST -> "map";
            case WEB_MAP_TERRAIN, TERRAIN_CHUNKS, TERRAIN_SCAN -> "terrain";
        };
    }

    void drawStatus() {
        final ClientPacketListener active = Minecraft.getInstance().getConnection();
        if (active != connection) {
            connection = active;
            values = null;
            editable = incompatible = false;
            if (active != null) {
                request();
            }
        }
        if (connection == null) {
            ImGui.textDisabled(I18n.get(PREFIX + "no_world"));
            return;
        }
        final boolean timeout = values == null && System.nanoTime() - requestedAt > 5_000_000_000L;
        final String message = incompatible ? "incompatible" : timeout ? "timeout" : values == null ? "loading" : editable ? "hint" : "read_only";
        ImGui.textWrapped(I18n.get(PREFIX + message));
        if (values != null || timeout || incompatible) {
            if (ImGui.smallButton(I18n.get(PREFIX + "refresh") + "###refresh_server")) {
                request();
            }
        }
    }

    private void request() {
        values = null;
        editable = incompatible = false;
        receiver = new WeakReference<>(this);
        requestedAt = System.nanoTime();
        RteClientNetwork.sendToServer(PacketServerConfig.request());
    }

    private void drawOption(ServerOption option) {
        if (values == null) {
            ImGui.textDisabled("—");
            return;
        }
        final int index = option.ordinal();
        ImGui.beginDisabled(!editable);
        if (option.toggle) {
            final boolean current = values[index] != 0;
            if (ImGui.checkbox(I18n.get(current ? "options.on" : "options.off") + "###value", current)) {
                change(option, current ? 0 : 1);
            }
        } else {
            final int[] holder = {values[index]};
            ImGui.setNextItemWidth(-1);
            if (ImGui.sliderInt("##value", holder, option.min, option.max)) {
                values[index] = Math.max(option.min, Math.min(option.max, holder[0]));
            }
            if (ImGui.isItemDeactivatedAfterEdit()) {
                change(option, values[index]);
            }
        }
        ImGui.endDisabled();
    }

    private void change(ServerOption option, int value) {
        if (editable && connection != null && connection == Minecraft.getInstance().getConnection()) {
            values[option.ordinal()] = value;
            RteClientNetwork.sendToServer(PacketServerConfig.change(option, value));
        }
    }
}
