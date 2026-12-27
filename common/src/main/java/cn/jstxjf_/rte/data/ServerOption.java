package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.RTEConfig;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public enum ServerOption {

    RAIL_EXTRAS("enableRailExtras", () -> flag(RTEConfig.enableRailExtras), v -> RTEConfig.enableRailExtras = v != 0),
    AUTO_TANGENT("enableAutoTangent", () -> flag(RTEConfig.enableAutoTangent), v -> RTEConfig.enableAutoTangent = v != 0),
    MANUAL_NOTCH("manualNotchMultiplier", 1, 10, () -> RTEConfig.manualNotchMultiplier, v -> RTEConfig.manualNotchMultiplier = v),
    REALISTIC_DRIVING("realisticManualDriving", () -> flag(RTEConfig.realisticManualDriving), v -> RTEConfig.realisticManualDriving = v != 0),
    CROSSING_INTERLOCK("crossingInterlock", () -> flag(RTEConfig.crossingInterlock), v -> RTEConfig.crossingInterlock = v != 0),
    VEHICLE_PATH_SYNC("allowVehiclePathSync", () -> flag(RTEConfig.allowVehiclePathSync), v -> RTEConfig.allowVehiclePathSync = v != 0),
    VEHICLE_MARKER_SYNC("allowVehicleMarkerSync", () -> flag(RTEConfig.allowVehicleMarkerSync), v -> RTEConfig.allowVehicleMarkerSync = v != 0),
    FULL_RAIL_SYNC("allowFullRailSync", () -> flag(RTEConfig.allowFullRailSync), v -> RTEConfig.allowFullRailSync = v != 0),
    WEB_MAP("webMapEnabled", () -> flag(RTEConfig.webMapEnabled), v -> RTEConfig.webMapEnabled = v != 0),
    WEB_MAP_PUBLIC("webMapPublic", () -> flag(RTEConfig.webMapPublic), v -> RTEConfig.webMapPublic = v != 0),
    WEB_MAP_LOGIN("webMapRequireLogin", () -> flag(RTEConfig.webMapRequireLogin), v -> RTEConfig.webMapRequireLogin = v != 0),
    WEB_MAP_PLAYERS("webMapShowPlayers", () -> flag(RTEConfig.webMapShowPlayers), v -> RTEConfig.webMapShowPlayers = v != 0),
    WEB_DISPATCH_LEVEL("webDispatchOpLevel", 0, 4, () -> RTEConfig.webDispatchOpLevel, v -> RTEConfig.webDispatchOpLevel = v),
    WEB_DISPATCH_BROADCAST("webDispatchBroadcast", () -> flag(RTEConfig.webDispatchBroadcast), v -> RTEConfig.webDispatchBroadcast = v != 0),
    WEB_MAP_TERRAIN("webMapTerrain", () -> flag(RTEConfig.webMapTerrain), v -> RTEConfig.webMapTerrain = v != 0),
    TERRAIN_CHUNKS("terrainChunksPerTick", 1, 64, () -> RTEConfig.terrainChunksPerTick, v -> RTEConfig.terrainChunksPerTick = v),
    TERRAIN_SCAN("terrainScanChunksPerTick", 0, 16, () -> RTEConfig.terrainScanChunksPerTick, v -> RTEConfig.terrainScanChunksPerTick = v),
    NETWORK_DIAGNOSTICS("enableNetworkDiagnostics", () -> flag(RTEConfig.enableNetworkDiagnostics), v -> RTEConfig.enableNetworkDiagnostics = v != 0);

    public final String key;
    public final boolean toggle;
    public final int min;
    public final int max;
    private final IntSupplier getter;
    private final IntConsumer setter;

    ServerOption(String key, IntSupplier getter, IntConsumer setter) {
        this(key, true, 0, 1, getter, setter);
    }

    ServerOption(String key, int min, int max, IntSupplier getter, IntConsumer setter) {
        this(key, false, min, max, getter, setter);
    }

    ServerOption(String key, boolean toggle, int min, int max, IntSupplier getter, IntConsumer setter) {
        this.key = key;
        this.toggle = toggle;
        this.min = min;
        this.max = max;
        this.getter = getter;
        this.setter = setter;
    }

    public int get() {
        return getter.getAsInt();
    }

    public void set(int value) {
        setter.accept(Math.max(min, Math.min(max, value)));
    }

    private static int flag(boolean value) {
        return value ? 1 : 0;
    }
}
