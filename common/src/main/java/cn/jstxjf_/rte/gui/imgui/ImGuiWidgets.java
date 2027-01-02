package cn.jstxjf_.rte.gui.imgui;

import cn.jstxjf_.rte.ClientConfig;
import cn.jstxjf_.rte.data.ConfigResponder;
import cn.jstxjf_.rte.render.SliceRailPreview;
import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.type.ImInt;
import imgui.type.ImString;
import net.minecraft.client.resources.language.I18n;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ImGuiWidgets {

    private static final Map<String, ImString> TEXT_BUFFERS = new HashMap<>();

    private ImGuiWidgets() {
    }

    static boolean beginSettingsWindow(String title, float defaultWidth, float defaultHeight, float minWidth, float minHeight) {
        final float width = ImGui.getIO().getDisplaySizeX();
        final float height = ImGui.getIO().getDisplaySizeY();
        ImGui.setNextWindowPos(width / 2, height / 2, ImGuiCond.FirstUseEver, .5f, .5f);
        ImGui.setNextWindowSize(Math.min(width * .94f, RteImGuiHost.scaled(defaultWidth)),
            Math.min(height * .92f, RteImGuiHost.scaled(defaultHeight)), ImGuiCond.FirstUseEver);
        ImGui.setNextWindowSizeConstraints(Math.min(width * .9f, RteImGuiHost.scaled(minWidth)),
            Math.min(height * .86f, RteImGuiHost.scaled(minHeight)), width, height);
        final boolean visible = ImGui.begin(title);
        if (width > 0 && height > 0 && !ImGui.isWindowDocked() && !ImGui.isMouseDown(0)) {
            final float x = ImGui.getWindowPosX();
            final float y = ImGui.getWindowPosY();
            final float right = Math.max(0, width - ImGui.getWindowWidth());
            final float bottom = Math.max(0, height - ImGui.getWindowHeight());
            if (x < 0 || x > right || y < 0 || y > bottom) {
                ImGui.setWindowPos(Math.max(0, Math.min(x, right)), Math.max(0, Math.min(y, bottom)));
            }
        }
        return visible;
    }

    public static ImString textBuffer(String id, String currentValue) {
        final ImString buffer = TEXT_BUFFERS.computeIfAbsent(id, k -> new ImString(currentValue == null ? "" : currentValue, 512));
        if (!ImGui.isAnyItemActive() && currentValue != null && !buffer.get().equals(currentValue)) {
            buffer.set(currentValue);
        }
        return buffer;
    }

    public static void clearTextBuffers(String idPrefix) {
        TEXT_BUFFERS.keySet().removeIf(key -> key.startsWith(idPrefix));
    }

    public static boolean drawResponders(String idPrefix, Map<String, String> configs, Map<String, ConfigResponder> responders) {
        if (configs == null || configs.isEmpty()) {
            return false;
        }
        boolean changed = false;
        final List<String> keys = new ArrayList<>(configs.keySet());
        Collections.sort(keys);
        boolean headerShown = false;
        for (final String key : keys) {
            final ConfigResponder responder = responders == null ? null : responders.get(key);
            if (responder == null) {
                continue;
            }
            if (!headerShown) {
                ImGui.text(t("gui.rte.custom_config.editable"));
                headerShown = true;
            }
            changed |= drawResponder(idPrefix, key, configs, responder, responderName(responder, key));
        }
        for (final String key : keys) {
            if (responders == null || !responders.containsKey(key)) {
                ImGui.textDisabled(key + " : " + configs.get(key));
            }
        }
        return changed;
    }

    static String responderName(ConfigResponder responder, String key) {
        if (responder instanceof ConfigResponder.BooleanToggle toggle) return toggle.name.getString();
        if (responder instanceof ConfigResponder.DoubleSlider slider) return slider.name.getString();
        if (responder instanceof ConfigResponder.CycleToggle cycle) return cycle.name.getString();
        if (responder instanceof ConfigResponder.TextField field) return field.name.getString();
        return key;
    }

    static boolean drawResponder(String idPrefix, String key, Map<String, String> configs, ConfigResponder responder, String label) {
        final String id = "###" + idPrefix + "_" + key;
        if (responder instanceof ConfigResponder.BooleanToggle toggle) {
            boolean now = toggle.defaultValue;
            try {
                now = Boolean.parseBoolean(configs.get(key));
            } catch (Exception ignored) {
            }
            if (ImGui.checkbox(label + id, now)) {
                final boolean next = !now;
                configs.put(key, String.valueOf(next));
                toggle.saveConsumer.accept(next);
                return true;
            }
        } else if (responder instanceof ConfigResponder.DoubleSlider slider) {
            float now = (float) slider.defaultValue;
            try {
                now = Float.parseFloat(configs.get(key));
            } catch (Exception ignored) {
            }
            final float[] holder = {now};
            if (ImGui.sliderFloat(label + id, holder, (float) slider.min, (float) slider.max)) {
                final double value = holder[0];
                configs.put(key, String.valueOf(value));
                slider.saveConsumer.accept(value);
                return true;
            }
        } else if (responder instanceof ConfigResponder.CycleToggle cycle) {
            int now = cycle.defaultValue;
            try {
                now = Integer.parseInt(configs.get(key));
            } catch (Exception ignored) {
            }
            final ImInt holder = new ImInt(Math.max(0, Math.min(cycle.values.size() - 1, now)));
            if (ImGui.combo(label + id, holder, cycle.values.toArray(new String[0]))) {
                configs.put(key, String.valueOf(holder.get()));
                cycle.saveConsumer.accept(holder.get());
                return true;
            }
        } else if (responder instanceof ConfigResponder.TextField field) {
            final ImString buffer = textBuffer(idPrefix + "_" + key, field.transformer.apply(configs.get(key)));
            if (ImGui.inputText(label + id, buffer)) {
                configs.put(key, buffer.get());
                field.saveConsumer.accept(buffer.get());
                return true;
            }
        }
        return false;
    }

    public static void drawSlicePreview(String idPrefix) {
        if (ImGui.checkbox(t("gui.rte.slice_preview.enable") + "###" + idPrefix + "_rail_preview", ClientConfig.sliceRailPreview)) {
            ClientConfig.sliceRailPreview = !ClientConfig.sliceRailPreview;
            ClientConfig.save();
        }
        final SliceRailPreview.Status status = SliceRailPreview.status();
        if (status.phase() == SliceRailPreview.Phase.READY) {
            ImGui.textDisabled(I18n.get("gui.rte.slice_preview.ready", status.added(), status.replaced(), status.removed()));
            if (status.truncated()) {
                ImGui.textDisabled(t("gui.rte.slice_preview.truncated"));
            }
        } else {
            ImGui.textDisabled(t("gui.rte.slice_preview." + status.phase().name().toLowerCase(java.util.Locale.ROOT)));
        }
    }

    private static String t(String key) {
        return net.minecraft.client.resources.language.I18n.get(key);
    }
}
