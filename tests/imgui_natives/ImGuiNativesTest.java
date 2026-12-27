import cn.jstxjf_.rte.gui.imgui.ImGuiNatives;

import java.util.Map;
import java.util.Set;

public class ImGuiNativesTest {

    private static int failures;

    private static void eq(String name, Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }

    public static void main(String[] args) {
        final String arm64 = "/rte/natives/android-arm64/libimgui-java64.so";
        eq("android aarch64", arm64, ImGuiNatives.bundledResource("Linux", "aarch64", true));
        eq("android arm64 alias", arm64, ImGuiNatives.bundledResource("Linux", "arm64", true));
        eq("desktop linux arm64 keeps upstream loader", null, ImGuiNatives.bundledResource("Linux", "aarch64", false));
        eq("android x86_64 unsupported", null, ImGuiNatives.bundledResource("Linux", "x86_64", true));
        eq("windows untouched", null, ImGuiNatives.bundledResource("Windows 11", "amd64", false));
        eq("missing arch", null, ImGuiNatives.bundledResource("Linux", null, true));

        eq("android root env", true, ImGuiNatives.isAndroid(Map.of("ANDROID_ROOT", "/system"), path -> false));
        eq("android data env", true, ImGuiNatives.isAndroid(Map.of("ANDROID_DATA", "/data"), path -> false));
        eq("build prop only", true, ImGuiNatives.isAndroid(Map.of(), Set.of("/system/build.prop")::contains));
        eq("plain linux", false, ImGuiNatives.isAndroid(Map.of("HOME", "/home/a"), path -> false));

        eq("hex digest", "00ff10", ImGuiNatives.hex(new byte[]{0, (byte) 0xff, 0x10}));
        if (failures > 0) {
            System.exit(1);
        }
        System.out.println("ImGuiNativesTest OK");
    }
}
