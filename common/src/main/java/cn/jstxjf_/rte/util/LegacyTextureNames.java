package cn.jstxjf_.rte.util;

import java.util.Locale;

public final class LegacyTextureNames {

    public static final String DEFAULT_TEXTURE = "default.png";

    private LegacyTextureNames() {
    }

    public static boolean isNestedDefault(String textureName) {
        if (textureName == null) {
            return false;
        }
        final String trimmed = textureName.trim();
        final int slash = Math.max(trimmed.lastIndexOf('/'), trimmed.lastIndexOf('\\'));
        return slash >= 0 && trimmed.substring(slash + 1).toLowerCase(Locale.ROOT).equals(DEFAULT_TEXTURE);
    }
}
