package cn.jstxjf_.rte.mixinplugin;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class RTEMixinPlugin implements IMixinConfigPlugin {

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        final String disabled = System.getProperty("rte.disableMixins", "");
        final String simpleName = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        if (!disabled.isBlank()) {
            for (final String name : disabled.split(",")) {
                if (name.trim().equals(simpleName)) {
                    return false;
                }
            }
        }
        return !simpleName.equals("GLFWMixin") || supportsWindowCreation(targetClassName);
    }

    private static boolean supportsWindowCreation(String targetClassName) {
        if (System.getenv("ANDROID_ROOT") != null && System.getenv("ANDROID_DATA") != null) {
            return false;
        }
        try (InputStream stream = RTEMixinPlugin.class.getClassLoader().getResourceAsStream(
                targetClassName.replace('.', '/') + ".class")) {
            if (stream == null) {
                return false;
            }
            final ClassNode target = new ClassNode();
            new ClassReader(stream).accept(target, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            final int required = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC;
            return target.methods.stream().anyMatch(method -> method.name.equals("nglfwCreateWindow")
                && method.desc.equals("(IIJJJ)J") && (method.access & required) == required);
        } catch (IOException | RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        final List<String> mixins = new ArrayList<>();
        if (isClassPresent("com.oracle.truffle.api.TruffleLanguage")) {
            mixins.add("FQTruffleLanguage");
        }
        if (isClassPresent("com.oracle.truffle.runtime.hotspot.HotSpotTruffleRuntimeAccess")) {
            mixins.add("FQHotSpotTruffleRuntimeAccess");
        }
        if (isClassPresent("net.minecraftforge.registries.ForgeRegistry")) {
            mixins.add("ForgeRegistryAliasMixin");
        }
        return mixins;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    private static boolean isClassPresent(String name) {
        return RTEMixinPlugin.class.getClassLoader().getResource(name.replace('.', '/') + ".class") != null;
    }
}
