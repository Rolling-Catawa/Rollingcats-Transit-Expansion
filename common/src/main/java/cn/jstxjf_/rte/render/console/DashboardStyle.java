package cn.jstxjf_.rte.render.console;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public enum DashboardStyle {
    METRO,
    DMI;

    private static DashboardStyle current;

    public static DashboardStyle current() {
        if (current == null) {
            current = load();
        }
        return current;
    }

    public static DashboardStyle toggle() {
        current = current() == METRO ? DMI : METRO;
        save();
        return current;
    }

    public String translationKey() {
        return "gui.rte.dashboard.style." + name().toLowerCase(java.util.Locale.ROOT);
    }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("rte-client.json");
    }

    private static DashboardStyle load() {
        try {
            final Path path = file();
            if (Files.exists(path)) {
                final JsonObject json = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
                if (json.has("dashboardStyle")) {
                    return valueOf(json.get("dashboardStyle").getAsString());
                }
            }
        } catch (Exception ignored) {
        }
        return METRO;
    }

    private static void save() {
        try {
            final Path path = file();
            final JsonObject json = Files.exists(path) ? JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject() : new JsonObject();
            json.addProperty("dashboardStyle", current.name());
            Files.createDirectories(path.getParent());
            Files.writeString(path, json.toString(), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }
}
