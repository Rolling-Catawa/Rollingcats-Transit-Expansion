package cn.jstxjf_.rte.gui.imgui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

public final class ImGuiNatives {

    public static final String LIBRARY_PATH_PROPERTY = "imgui.library.path";
    public static final String LIBRARY_FILE = "libimgui-java64.so";

    static final boolean ANDROID = isAndroid(System.getenv(), path -> Files.exists(Path.of(path)));

    private ImGuiNatives() {
    }

    public static String bundledResource(String osName, String osArch, boolean android) {
        if (!android || osName == null || osArch == null || !osName.toLowerCase(Locale.ROOT).contains("linux")) {
            return null;
        }
        return switch (osArch.toLowerCase(Locale.ROOT)) {
            case "aarch64", "arm64" -> "/rte/natives/android-arm64/" + LIBRARY_FILE;
            case "x86_64", "amd64" -> "/rte/natives/android-x86_64/" + LIBRARY_FILE;
            default -> null;
        };
    }

    public static boolean isAndroid(Map<String, String> environment, Predicate<String> fileExists) {
        return environment.containsKey("ANDROID_ROOT") || environment.containsKey("ANDROID_DATA") || fileExists.test("/system/build.prop");
    }

    public static String hex(byte[] bytes) {
        final StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (final byte value : bytes) {
            builder.append(Character.forDigit((value >> 4) & 0xF, 16)).append(Character.forDigit(value & 0xF, 16));
        }
        return builder.toString();
    }

    public static Path prepare() throws IOException {
        if (System.getProperty(LIBRARY_PATH_PROPERTY) != null) {
            return null;
        }
        final String resource = bundledResource(System.getProperty("os.name"), System.getProperty("os.arch"), ANDROID);
        if (resource == null) {
            return null;
        }
        final byte[] bytes;
        try (InputStream stream = ImGuiNatives.class.getResourceAsStream(resource)) {
            if (stream == null) {
                return null;
            }
            bytes = stream.readAllBytes();
        }
        final Path directory = Path.of(System.getProperty("java.io.tmpdir")).resolve("rte-imgui-natives").resolve(hex(sha1(bytes)));
        final Path library = directory.resolve(LIBRARY_FILE);
        if (!Files.isRegularFile(library) || Files.size(library) != bytes.length) {
            Files.createDirectories(directory);
            final Path temporary = Files.createTempFile(directory, "imgui", ".tmp");
            Files.write(temporary, bytes);
            Files.move(temporary, library, StandardCopyOption.REPLACE_EXISTING);
        }
        System.setProperty(LIBRARY_PATH_PROPERTY, directory.toString());
        return library;
    }

    private static byte[] sha1(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-1").digest(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
