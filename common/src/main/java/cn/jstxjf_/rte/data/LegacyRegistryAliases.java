package cn.jstxjf_.rte.data;

import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public final class LegacyRegistryAliases {

    private static final Map<ResourceLocation, ResourceLocation> TARGETS = new ConcurrentHashMap<>();

    private LegacyRegistryAliases() {
    }

    public static ResourceLocation resolve(ResourceLocation id, Predicate<ResourceLocation> registered) {
        if (id == null || !LegacyIdAliases.LEGACY_NAMESPACE.equals(id.getNamespace()) || registered.test(id)) {
            return id;
        }
        return TARGETS.computeIfAbsent(id, LegacyRegistryAliases::target);
    }

    private static ResourceLocation target(ResourceLocation id) {
        final String target = LegacyIdAliases.alias(id.getNamespace(), id.getPath(), false);
        return target == null ? id : ResourceLocation.tryParse(target);
    }
}
