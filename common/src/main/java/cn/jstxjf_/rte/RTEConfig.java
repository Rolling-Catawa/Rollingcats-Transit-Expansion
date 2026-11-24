package cn.jstxjf_.rte;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.server.MinecraftServer;

import java.nio.file.Files;
import java.nio.file.Path;

public class RTEConfig {

    private static Path path;

    public static boolean enableRailExtras = true;
    public static boolean enableAutoTangent = false;
    public static int manualNotchMultiplier = 1;
    public static boolean allowVehiclePathSync = true;
    public static boolean allowVehicleMarkerSync = true;
    public static boolean allowFullRailSync = true;
    public static boolean enableNetworkDiagnostics = false;
    public static boolean webMapEnabled = true;
    public static boolean webMapPublic = false;
    public static boolean webMapTerrain = true;
    public static int terrainChunksPerTick = 4;
    public static int terrainScanChunksPerTick = 2;
    public static boolean webMapRequireLogin = false;
    public static int webDispatchOpLevel = 2;
    public static boolean webMapShowPlayers = false;
    public static boolean webDispatchBroadcast = false;
    public static boolean crossingInterlock = false;
    public static boolean realisticManualDriving = true;

    public static void load(MinecraftServer server) {
        loadFile(server);
        cn.jstxjf_.rte.data.TrainPhysicsStore.bindStorage(
            server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("rte_train_physics.json"), realisticManualDriving);
        cn.jstxjf_.rte.data.FreeConsistService.bindStorage(
            server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("rte_free_consists.json"));
        cn.jstxjf_.rte.web.WebStorage.onServerStarted(server);
    }

    private static void loadFile(MinecraftServer server) {
        path = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("rte_config.json");
        cn.jstxjf_.rte.data.DepotRailRules.bindStorage(
            server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("rte_depot_rules.json"));
        if (!Files.exists(path)) {
            save();
            return;
        }
        try {
            JsonObject configObject = RTE.JSON_PARSER.parse(Files.readString(path)).getAsJsonObject();
            enableRailExtras = readBoolean(configObject, "enableRailExtras", true);
            enableAutoTangent = readBoolean(configObject, "enableAutoTangent", false);
            manualNotchMultiplier = configObject.has("manualNotchMultiplier")
                ? Math.max(1, Math.min(10, configObject.get("manualNotchMultiplier").getAsInt()))
                : 1;
            allowVehiclePathSync = readBoolean(configObject, "allowVehiclePathSync", true);
            allowVehicleMarkerSync = readBoolean(configObject, "allowVehicleMarkerSync", true);
            allowFullRailSync = readBoolean(configObject, "allowFullRailSync", true);
            enableNetworkDiagnostics = readBoolean(configObject, "enableNetworkDiagnostics", false);
            webMapEnabled = readBoolean(configObject, "webMapEnabled", true);
            webMapPublic = readBoolean(configObject, "webMapPublic", false);
            webMapTerrain = readBoolean(configObject, "webMapTerrain", true);
            terrainChunksPerTick = configObject.has("terrainChunksPerTick")
                ? Math.max(1, Math.min(64, configObject.get("terrainChunksPerTick").getAsInt()))
                : 4;
            terrainScanChunksPerTick = configObject.has("terrainScanChunksPerTick")
                ? Math.max(0, Math.min(16, configObject.get("terrainScanChunksPerTick").getAsInt()))
                : 2;
            webMapRequireLogin = readBoolean(configObject, "webMapRequireLogin", false);
            webDispatchOpLevel = configObject.has("webDispatchOpLevel")
                ? Math.max(0, Math.min(4, configObject.get("webDispatchOpLevel").getAsInt()))
                : 2;
            webMapShowPlayers = readBoolean(configObject, "webMapShowPlayers", false);
            webDispatchBroadcast = readBoolean(configObject, "webDispatchBroadcast", false);
            crossingInterlock = readBoolean(configObject, "crossingInterlock", false);
            realisticManualDriving = readBoolean(configObject, "realisticManualDriving", true);
            if (java.util.stream.Stream.of("webMapEnabled", "webMapPublic", "webMapTerrain", "terrainChunksPerTick", "webMapRequireLogin",
                "webDispatchOpLevel", "webMapShowPlayers", "terrainScanChunksPerTick", "webDispatchBroadcast", "crossingInterlock", "realisticManualDriving").anyMatch(key -> !configObject.has(key))) {
                save();
            }
        } catch (Exception ex) {
            RTE.LOGGER.warn("Failed loading RTE server config:", ex);
            save();
        }
    }

    public static void save() {
        try {
            if (path == null) return;
            JsonObject configObject = new JsonObject();
            configObject.addProperty("enableRailExtras", enableRailExtras);
            configObject.addProperty("enableAutoTangent", enableAutoTangent);
            configObject.addProperty("manualNotchMultiplier", manualNotchMultiplier);
            configObject.addProperty("allowVehiclePathSync", allowVehiclePathSync);
            configObject.addProperty("allowVehicleMarkerSync", allowVehicleMarkerSync);
            configObject.addProperty("allowFullRailSync", allowFullRailSync);
            configObject.addProperty("enableNetworkDiagnostics", enableNetworkDiagnostics);
            configObject.addProperty("webMapEnabled", webMapEnabled);
            configObject.addProperty("webMapPublic", webMapPublic);
            configObject.addProperty("webMapTerrain", webMapTerrain);
            configObject.addProperty("terrainChunksPerTick", terrainChunksPerTick);
            configObject.addProperty("terrainScanChunksPerTick", terrainScanChunksPerTick);
            configObject.addProperty("webMapRequireLogin", webMapRequireLogin);
            configObject.addProperty("webDispatchOpLevel", webDispatchOpLevel);
            configObject.addProperty("webMapShowPlayers", webMapShowPlayers);
            configObject.addProperty("webDispatchBroadcast", webDispatchBroadcast);
            configObject.addProperty("crossingInterlock", crossingInterlock);
            configObject.addProperty("realisticManualDriving", realisticManualDriving);
            cn.jstxjf_.rte.util.AtomicFileWriter.writeString(path,
                new GsonBuilder().setPrettyPrinting().create().toJson(configObject));
        } catch (Exception ex) {
            RTE.LOGGER.warn("Failed saving RTE server config:", ex);
        }
    }

    private static boolean readBoolean(JsonObject configObject, String key, boolean fallback) {
        return configObject.has(key) ? configObject.get(key).getAsBoolean() : fallback;
    }
}
