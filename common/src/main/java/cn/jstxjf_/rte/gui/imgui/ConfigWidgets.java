package cn.jstxjf_.rte.gui.imgui;

import imgui.ImGui;
import imgui.type.ImFloat;
import imgui.type.ImInt;
import net.minecraft.client.resources.language.I18n;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

final class ConfigWidgets {

    private ConfigWidgets() {
    }

    static Runnable toggle(BooleanSupplier get, Consumer<Boolean> set) {
        return () -> {
            final boolean current = get.getAsBoolean();
            if (ImGui.checkbox(I18n.get(current ? "options.on" : "options.off") + "###value", current)) {
                set.accept(!current);
            }
        };
    }

    static Runnable integer(IntSupplier get, int min, int max, IntConsumer set) {
        final ImInt value = new ImInt(get.getAsInt());
        return () -> {
            ImGui.setNextItemWidth(-1);
            if (ImGui.inputInt("##value", value)) {
                set.accept(Math.max(min, Math.min(max, value.get())));
            }
            if (!ImGui.isItemActive()) {
                value.set(get.getAsInt());
            }
        };
    }

    static Runnable decimal(DoubleSupplier get, double min, double max, DoubleConsumer set) {
        final ImFloat value = new ImFloat((float) get.getAsDouble());
        return () -> {
            ImGui.setNextItemWidth(-1);
            if (ImGui.inputFloat("##value", value, 0.25F, 1F, "%.3f") && Float.isFinite(value.get())) {
                set.accept(Math.max(min, Math.min(max, value.get())));
            }
            if (!ImGui.isItemActive()) {
                value.set((float) get.getAsDouble());
            }
        };
    }

    static Runnable choice(Supplier<String> get, String[] values, String[] labels, Consumer<String> set) {
        final ImInt selected = new ImInt();
        return () -> {
            final String current = get.get();
            selected.set(-1);
            for (int i = 0; i < values.length; i++) {
                if (values[i].equalsIgnoreCase(current)) {
                    selected.set(i);
                    break;
                }
            }
            ImGui.setNextItemWidth(-1);
            if (ImGui.combo("##value", selected, labels)) {
                set.accept(values[selected.get()]);
            }
        };
    }
}
