package cn.jstxjf_.rte.gui.imgui;

import java.util.List;
import java.util.Locale;

public final class ConfigIndexTest {
    private static void check(boolean value) {
        if (!value) throw new AssertionError();
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        boolean legacy = args.length == 0 || args[0].equals("legacy");
        String version = legacy ? "1.20.1" : "1.21.1";
        check(ClientOptionSupport.available("atlasMaxSize", version));
        if (legacy) check(!ClientOptionSupport.available("atlasMaxSize", "1.19.2"));
        for (String key : List.of("vehicleMeshDiskCache", "asyncVehicleModelLoading", "overrideMtrScreens", "preloadHeapCeilingPercent", "fixLegacyPlugDoorX")) {
            check(ClientOptionSupport.available(key, version) == legacy);
        }
        for (String key : List.of("enableSmoke", "legacyDoorways", "railDistanceRendererInterval", "useEditBoxSetRailRolling")) {
            check(ClientOptionSupport.available(key, version));
        }
        final int[] edits = {0};
        final ConfigIndex index = new ConfigIndex("全部");
        index.page("display", "画面");
        index.group("司机台");
        index.add("rte-client.json", "hudSize", "仪表大小", "隐藏 HUD", "", false, () -> edits[0]++);
        index.page("compat", "兼容");
        index.group("车辆脚本");
        index.add("rte.json", "compat.scriptVehicle@jsblock", "JCM", "自动去重", "jcmJsChoice", false, () -> edits[0]++);
        index.page("server", "服务端");
        index.group("地图");
        index.add("rte_config.json", "webDispatchOpLevel", "调度", "权限", "", false, () -> edits[0]++);
        check(index.filter(""));
        check(!index.filter(""));
        check(index.visible("all").stream().map(ConfigIndex.Row::page).toList().equals(List.of("display", "compat", "server")));
        for (String term : List.of(" HUD SIZE  ", "HUD_Size", "hud-size", "RTE-client.json", "画面  隐藏", "司机台\t仪表")) {
            index.filter(term);
            check(index.visible("all").size() == 1 && index.visible("display").size() == 1);
        }
        for (String term : List.of("jcmJSChoice", "compat.scriptVehicle@jsblock", "JCM 去重", "兼容 车辆")) {
            index.filter(term);
            check(index.visible("all").size() == 1 && index.visible("compat").size() == 1);
        }
        index.filter("rte_config.json 调度");
        check(index.visible("all").size() == 1 && index.visible("server").size() == 1);
        index.filter("hud 调度");
        check(index.visible("all").isEmpty());
        check(edits[0] == 0);
        index.filter("custom");
        index.add("rte.json", "custom.afterReload", "脚本设置", "", "", true, () -> edits[0]++);
        check(index.filter("custom") && index.visible("all").size() == 1);
        index.visible("all").get(0).editor().run();
        check(edits[0] == 1);
        System.out.println("ConfigIndex: OK");
    }
}
