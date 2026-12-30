package cn.jstxjf_.rte.gui.imgui;

import com.mojang.blaze3d.platform.InputConstants;
import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

import static cn.jstxjf_.rte.gui.imgui.ImGuiScreenBase.t;
import static cn.jstxjf_.rte.gui.imgui.RteImGuiHost.scaled;

final class KeySettings {

    private static final String PREFIX = "gui.rte.config.client.";
    private final Runnable invalidate;
    private KeyMapping listening;
    private boolean show;

    KeySettings(Runnable invalidate) {
        this.invalidate = invalidate;
    }

    void register(ConfigIndex index) {
        final KeyMapping[] all = Minecraft.getInstance().options.keyMappings;
        final List<KeyMapping> tools = new ArrayList<>();
        final List<KeyMapping> driving = new ArrayList<>();
        for (final KeyMapping mapping : all) {
            if (!mapping.getName().startsWith("key.rte.")) continue;
            switch (mapping.getName()) {
                case "key.rte.rail_edit", "key.rte.train_screen", "key.rte.config_screen", "key.rte.debug" -> tools.add(mapping);
                default -> driving.add(mapping);
            }
        }
        if (tools.isEmpty() && driving.isEmpty()) return;
        index.page("keys", t(PREFIX + "tab.keys"));
        index.group(t(PREFIX + "group.tools"));
        for (final KeyMapping key : tools) registerKey(index, key, all);
        index.group(t(PREFIX + "group.driving"));
        for (final KeyMapping key : driving) registerKey(index, key, all);
    }

    private void registerKey(ConfigIndex index, KeyMapping key, KeyMapping[] all) {
        final List<String> conflicts = new ArrayList<>();
        if (!key.isUnbound()) {
            for (final KeyMapping other : all) {
                if (key != other && key.same(other)) conflicts.add(t(other.getName()));
            }
        }
        final String binding = key.getTranslatedKeyMessage().getString();
        final String help = conflicts.isEmpty() ? "" : t(PREFIX + "key_conflict", String.join(", ", conflicts));
        index.add("options.txt", "key_" + key.getName(), t(key.getName()), help,
            binding + " " + key.saveString() + " " + key.getDefaultKey().getName(), false, () -> {
                final String reset = t("controls.reset");
                final float right = ImGui.calcTextSize(reset).x + scaled(16);
                final float width = Math.max(scaled(48), ImGui.getContentRegionAvailX() - right - scaled(8));
                if (ImGui.button(binding + "###binding", width, 0)) {
                    listening = key;
                    show = true;
                }
                if (ImGui.isItemHovered()) ImGui.setTooltip(t(PREFIX + "key_default", key.getDefaultKey().getDisplayName().getString()));
                ImGui.sameLine();
                ImGui.beginDisabled(key.isDefault());
                if (ImGui.button(reset + "###reset", right, 0)) bind(key, key.getDefaultKey());
                ImGui.endDisabled();
            });
    }

    boolean keyPressed(int keyCode, int scanCode) {
        if (listening == null) return false;
        if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
            bind(listening, InputConstants.getKey(keyCode, scanCode));
        }
        listening = null;
        return true;
    }

    void drawPrompt() {
        final String id = t(PREFIX + "tab.keys") + "###rte_change_key";
        if (show) {
            ImGui.openPopup(id);
            show = false;
        }
        if (!ImGui.isPopupOpen(id)) {
            listening = null;
            return;
        }
        final float width = ImGui.getIO().getDisplaySizeX();
        ImGui.setNextWindowPos(width / 2, ImGui.getIO().getDisplaySizeY() / 2, ImGuiCond.Appearing, .5f, .5f);
        ImGui.setNextWindowSize(Math.min(width * .85f, scaled(420)), 0);
        if (ImGui.beginPopupModal(id, ImGuiWindowFlags.AlwaysAutoResize)) {
            if (listening != null) {
                ImGui.textWrapped(t(listening.getName()));
                ImGui.textWrapped(t(PREFIX + "key_prompt"));
                ImGui.separator();
                if (ImGui.button(t(PREFIX + "unbind"))) {
                    bind(listening, InputConstants.UNKNOWN);
                    listening = null;
                }
                ImGui.sameLine();
                if (ImGui.button(t("gui.cancel"))) listening = null;
                if (listening != null && !ImGui.isAnyItemHovered()) {
                    for (int button = 0; button < 5; button++) {
                        if (ImGui.isMouseClicked(button)) {
                            bind(listening, InputConstants.Type.MOUSE.getOrCreate(button));
                            listening = null;
                            break;
                        }
                    }
                }
            }
            if (listening == null) ImGui.closeCurrentPopup();
            ImGui.endPopup();
        }
    }

    private void bind(KeyMapping mapping, InputConstants.Key key) {
        Minecraft.getInstance().options.setKey(mapping, key);
        KeyMapping.resetMapping();
        invalidate.run();
    }
}
