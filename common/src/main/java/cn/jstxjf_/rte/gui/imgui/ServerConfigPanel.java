package cn.jstxjf_.rte.gui.imgui;

import cn.jstxjf_.rte.bridge.network.RteClientNetwork;
import cn.jstxjf_.rte.data.ServerOption;
import cn.jstxjf_.rte.network.PacketServerConfig;
import imgui.ImGui;
import imgui.type.ImInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

public final class ServerConfigPanel {

    private static final String PREFIX = "gui.rte.config.server.";

    private static int[] values;
    private static boolean editable;
    private boolean requested;

    public static void receive(boolean mayEdit, int[] received) {
        editable = mayEdit;
        values = received;
    }

    public void draw() {
        if (Minecraft.getInstance().getConnection() == null) {
            values = null;
            requested = false;
            ImGui.textDisabled(I18n.get(PREFIX + "no_world"));
            return;
        }
        if (!requested) {
            requested = true;
            values = null;
            RteClientNetwork.sendToServer(PacketServerConfig.request());
        }
        final ServerOption[] options = ServerOption.values();
        final int[] current = values;
        if (current == null || current.length != options.length) {
            ImGui.textDisabled(I18n.get(PREFIX + "loading"));
            return;
        }
        final boolean locked = !editable;
        ImGui.textWrapped(I18n.get(PREFIX + (locked ? "read_only" : "hint")));
        ImGui.spacing();
        if (locked) {
            ImGui.beginDisabled();
        }
        for (final ServerOption option : options) {
            drawOption(option, current);
        }
        if (locked) {
            ImGui.endDisabled();
        }
    }

    private static void drawOption(ServerOption option, int[] current) {
        final int index = option.ordinal();
        final String label = I18n.get(PREFIX + option.key) + "###srv_" + option.key;
        if (option.toggle) {
            if (ImGui.checkbox(label, current[index] != 0)) {
                change(option, current, current[index] == 0 ? 1 : 0);
            }
        } else {
            final int[] holder = {current[index]};
            ImGui.setNextItemWidth(RteImGuiHost.scaled(160));
            if (ImGui.sliderInt(label, holder, option.min, option.max)) {
                current[index] = holder[0];
            }
            if (ImGui.isItemDeactivatedAfterEdit()) {
                RteClientNetwork.sendToServer(PacketServerConfig.change(option, current[index]));
            }
        }
        ConfigWidgets.describe(PREFIX + option.key + ".description", option.key);
    }

    private static void change(ServerOption option, int[] current, int value) {
        current[option.ordinal()] = value;
        RteClientNetwork.sendToServer(PacketServerConfig.change(option, value));
    }
}
