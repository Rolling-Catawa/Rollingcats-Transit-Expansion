package cn.jstxjf_.rte.gui.imgui;

final class ClientOptionSupport {
    private ClientOptionSupport() {}

    static boolean available(String key, String version) {
        return switch (key) {
            case "overrideMtrScreens", "fixLegacyPlugDoorX", "asyncVehicleModelLoading", "enableBbModelPreload",
                 "bbModelPreloadLimit", "preloadHeapCeilingPercent", "preloadIdleReleaseMinutes",
                 "vehicleMeshDiskCache", "vehicleMeshCacheMaxMb" -> false;
            default -> true;
        };
    }
}
