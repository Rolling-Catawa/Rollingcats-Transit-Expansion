package cn.jstxjf_.rte;

import org.mtr.mapping.registry.CommandBuilder;

public final class DevExtensions {

    private static final String IMPLEMENTATION = "cn.jstxjf_.rte.dev.DevTools";
    private static final Hooks NONE = new Hooks() {
    };
    private static volatile Hooks hooks;

    private DevExtensions() {
    }

    public static Hooks hooks() {
        Hooks current = hooks;
        if (current == null) {
            current = load();
            hooks = current;
        }
        return current;
    }

    public static boolean present() {
        return hooks() != NONE;
    }

    private static Hooks load() {
        try {
            final Class<?> type = Class.forName(IMPLEMENTATION, true, DevExtensions.class.getClassLoader());
            final Hooks loaded = (Hooks) type.getDeclaredConstructor().newInstance();
            RTE.LOGGER.info("[DevExtensions] development tools loaded");
            return loaded;
        } catch (ClassNotFoundException e) {
            return NONE;
        } catch (ReflectiveOperationException | ClassCastException e) {
            RTE.LOGGER.warn("[DevExtensions] failed to load development tools", e);
            return NONE;
        }
    }

    public interface Hooks {

        default void registerRteCommands(CommandBuilder<?> commandBuilder) {
        }

        default void clientTick() {
        }
    }
}
