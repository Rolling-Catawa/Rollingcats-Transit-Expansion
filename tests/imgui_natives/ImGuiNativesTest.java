import cn.jstxjf_.rte.gui.imgui.ImGuiNatives;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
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

    private static void checkExtraction(String arch, String resource) throws IOException {
        System.setProperty("os.name", "Linux");
        System.setProperty("os.arch", arch);
        System.clearProperty(ImGuiNatives.LIBRARY_PATH_PROPERTY);
        final Path file = ImGuiNatives.prepare();
        eq("library file", ImGuiNatives.LIBRARY_FILE, file.getFileName().toString());
        eq("library directory", file.getParent().toString(), System.getProperty(ImGuiNatives.LIBRARY_PATH_PROPERTY));
        try (var stream = ImGuiNatives.class.getResourceAsStream(resource)) {
            eq(arch + " extracted bytes", true, Arrays.equals(stream.readAllBytes(), Files.readAllBytes(file)));
        }
        eq("keep existing library path", null, ImGuiNatives.prepare());
        System.clearProperty(ImGuiNatives.LIBRARY_PATH_PROPERTY);
        eq("reuse extracted library", file, ImGuiNatives.prepare());
    }

    public static void main(String[] args) throws IOException {
        final String arm64 = "/rte/natives/android-arm64/libimgui-java64.so";
        eq("android aarch64", arm64, ImGuiNatives.bundledResource("Linux", "aarch64", true));
        eq("android arm64 alias", arm64, ImGuiNatives.bundledResource("Linux", "arm64", true));
        eq("desktop linux arm64 keeps upstream loader", null, ImGuiNatives.bundledResource("Linux", "aarch64", false));
        final String x64 = "/rte/natives/android-x86_64/libimgui-java64.so";
        eq("android x86_64", x64, ImGuiNatives.bundledResource("Linux", "x86_64", true));
        eq("android amd64 alias", x64, ImGuiNatives.bundledResource("Linux", "AMD64", true));
        eq("desktop linux x64 keeps upstream loader", null, ImGuiNatives.bundledResource("Linux", "amd64", false));
        eq("android x86 unsupported", null, ImGuiNatives.bundledResource("Linux", "x86", true));
        eq("android armv7 unsupported", null, ImGuiNatives.bundledResource("Linux", "armv7l", true));
        eq("windows untouched", null, ImGuiNatives.bundledResource("Windows 11", "amd64", false));
        eq("missing arch", null, ImGuiNatives.bundledResource("Linux", null, true));

        eq("android root env", true, ImGuiNatives.isAndroid(Map.of("ANDROID_ROOT", "/system"), path -> false));
        eq("android data env", true, ImGuiNatives.isAndroid(Map.of("ANDROID_DATA", "/data"), path -> false));
        eq("build prop only", true, ImGuiNatives.isAndroid(Map.of(), Set.of("/system/build.prop")::contains));
        eq("plain linux", false, ImGuiNatives.isAndroid(Map.of("HOME", "/home/a"), path -> false));

        eq("hex digest", "00ff10", ImGuiNatives.hex(new byte[]{0, (byte) 0xff, 0x10}));
        checkExtraction("aarch64", arm64);
        checkExtraction("amd64", x64);
        if (failures > 0) {
            System.exit(1);
        }
        System.out.println("ImGuiNativesTest OK");
    }
}
