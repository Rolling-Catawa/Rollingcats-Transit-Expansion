package cn.jstxjf_.rte.data;

import java.util.Set;

public final class LegacyIdAliases {

    public static final String LEGACY_NAMESPACE = "mtrsteamloco";
    public static final String TARGET_NAMESPACE = "rte";

    private static final Set<String> ALIASED_PATHS = Set.of("direct_node");

    private LegacyIdAliases() {
    }

    public static String alias(String namespace, String path, boolean registered) {
        return !registered && LEGACY_NAMESPACE.equals(namespace) && ALIASED_PATHS.contains(path) ? TARGET_NAMESPACE + ":" + path : null;
    }
}
