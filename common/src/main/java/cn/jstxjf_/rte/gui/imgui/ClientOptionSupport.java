package cn.jstxjf_.rte.gui.imgui;

final class ClientOptionSupport {
    private ClientOptionSupport() {}

    static boolean available(String key, String version) {
        return !"atlasMaxSize".equals(key) || !"1.19.2".equals(version);
    }
}
