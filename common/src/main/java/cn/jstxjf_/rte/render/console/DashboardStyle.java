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

    private static final float[] HUD_SCALES = {1F, 0.75F, 0.55F, 0F};
    private static final int DEFAULT_HUD_SIZE = 2;

    private static DashboardStyle current;
    private static int hudSize = -1;

    public static DashboardStyle current() {
        if (current == null) {
            current = load();
        }
        return current;
    }

    public static float hudScale() {
        current();
        return HUD_SCALES[hudSize];
    }

    public static int hudSize() {
        current();
        return hudSize;
    }

    public static void cycleHudSize() {
        setHudSize((hudSize() + 1) % HUD_SCALES.length);
    }

    public static void setHudSize(int size) {
        current();
        hudSize = Math.max(0, Math.min(HUD_SCALES.length - 1, size));
        save();
    }

    public static void setCurrent(DashboardStyle style) {
        current();
        current = style;
        save();
    }

    public static DashboardStyle toggle() {
        setCurrent(current() == METRO ? DMI : METRO);
        return current;
    }

    public String translationKey() {
        return "gui.rte.dashboard.style." + name().toLowerCase(java.util.Locale.ROOT);
    }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("rte-client.json");
    }

    private static DashboardStyle load() {
        hudSize = DEFAULT_HUD_SIZE;
        DashboardStyle style = METRO;
        try {
            final Path path = file();
            if (Files.exists(path)) {
                final JsonObject json = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
                if (json.has("dashboardStyle")) {
                    style = valueOf(json.get("dashboardStyle").getAsString());
                }
                if (json.has("hudSize")) {
                    hudSize = Math.max(0, Math.min(HUD_SCALES.length - 1, json.get("hudSize").getAsInt()));
                }
            }
        } catch (Exception ignored) {
        }
        return style;
    }

    private static void save() {
        try {
            final Path path = file();
            final JsonObject json = Files.exists(path) ? JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject() : new JsonObject();
            json.addProperty("dashboardStyle", current.name());
            json.addProperty("hudSize", hudSize);
            Files.createDirectories(path.getParent());
            cn.jstxjf_.rte.util.AtomicFileWriter.writeString(path, json.toString());
        } catch (Exception ignored) {
        }
    }
}
