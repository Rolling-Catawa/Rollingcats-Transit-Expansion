package cn.jstxjf_.rte.gui.imgui;

import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.type.ImFloat;
import imgui.type.ImInt;
import net.minecraft.client.resources.language.I18n;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

final class ConfigWidgets {

    private final Map<String, ImInt> integers = new HashMap<>();
    private final Map<String, ImFloat> decimals = new HashMap<>();
    private boolean changed;
    private boolean reloadNeeded;

    boolean isChanged() {
        return changed;
    }

    boolean isReloadNeeded() {
        return reloadNeeded;
    }

    void markChanged() {
        changed = true;
    }

    void markReload() {
        changed = true;
        reloadNeeded = true;
    }

    void clearReload() {
        reloadNeeded = false;
    }

    boolean toggle(String name, String configKey, boolean current, Consumer<Boolean> setter) {
        final boolean clicked = ImGui.checkbox(label(name, configKey), current);
        describe(name + ".description", configKey);
        if (clicked) {
            setter.accept(!current);
            changed = true;
        }
        return clicked;
    }

    void reloadToggle(String name, String configKey, boolean current, Consumer<Boolean> setter) {
        if (toggle(name, configKey, current, setter)) {
            reloadNeeded = true;
        }
    }

    boolean integer(String name, String configKey, int current, int min, int max, IntConsumer setter) {
        final ImInt holder = integers.computeIfAbsent(configKey, key -> new ImInt(current));
        ImGui.setNextItemWidth(RteImGuiHost.scaled(160));
        final boolean edited = ImGui.inputInt(label(name, configKey), holder);
        if (edited) {
            setter.accept(Math.max(min, Math.min(max, holder.get())));
            changed = true;
        }
        if (ImGui.isItemDeactivated() || !ImGui.isItemActive() && !ImGui.isAnyItemActive()) {
            holder.set(Math.max(min, Math.min(max, edited ? holder.get() : current)));
        }
        describe(name + ".description", configKey);
        return edited;
    }

    boolean decimal(String name, String configKey, double current, double min, double max, DoubleConsumer setter) {
        final ImFloat holder = decimals.computeIfAbsent(configKey, key -> new ImFloat((float) current));
        ImGui.setNextItemWidth(RteImGuiHost.scaled(160));
        final boolean edited = ImGui.inputFloat(label(name, configKey), holder, 0.25F, 1F, "%.2f");
        if (edited) {
            setter.accept(Math.max(min, Math.min(max, holder.get())));
            changed = true;
        }
        if (ImGui.isItemDeactivated() || !ImGui.isItemActive() && !ImGui.isAnyItemActive()) {
            holder.set((float) Math.max(min, Math.min(max, edited ? holder.get() : current)));
        }
        describe(name + ".description", configKey);
        return edited;
    }

    boolean choice(String name, String configKey, String current, String[] values, String[] labels, Consumer<String> setter) {
        int selected = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i].equalsIgnoreCase(current)) {
                selected = i;
            }
        }
        final ImInt holder = new ImInt(selected);
        ImGui.setNextItemWidth(RteImGuiHost.scaled(220));
        final boolean picked = ImGui.combo(label(name, configKey), holder, labels);
        describe(name + ".description", configKey);
        if (picked) {
            setter.accept(values[holder.get()]);
            changed = true;
        }
        return picked;
    }

    static void describe(String descriptionKey, String configKey) {
        if (ImGui.isItemHovered()) {
            ImGui.setTooltip(configKey);
        }
        if (I18n.exists(descriptionKey)) {
            ImGui.pushStyleColor(ImGuiCol.Text, 0.62F, 0.62F, 0.66F, 1F);
            ImGui.indent();
            ImGui.textWrapped(I18n.get(descriptionKey));
            ImGui.unindent();
            ImGui.popStyleColor();
        }
        ImGui.spacing();
    }

    private static String label(String name, String configKey) {
        return I18n.get(name) + "###cfg_" + configKey;
    }
}
