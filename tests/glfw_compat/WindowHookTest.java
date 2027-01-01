import cn.jstxjf_.rte.mixinplugin.RTEMixinPlugin;

public final class WindowHookTest {
    private static final String HOOK = "cn.jstxjf_.rte.mixin.GLFWMixin";
    private static final RTEMixinPlugin PLUGIN = new RTEMixinPlugin();

    public static final class Desktop {
        static {
            if (System.getProperty("java.version") != null) throw new AssertionError("GLFW initialized during mixin selection");
        }

        public static long nglfwCreateWindow(int w, int h, long title, long monitor, long share) {
            return 0;
        }
    }

    public static final class Launcher {
        public static long glfwCreateWindow(int w, int h, CharSequence title, long monitor, long share) {
            return 0;
        }
    }

    public static final class Incompatible {
        public static int nglfwCreateWindow(int w, int h, long title, long monitor, long share) {
            return 0;
        }
    }

    private static void check(String target, boolean expected) {
        if (PLUGIN.shouldApplyMixin(target, HOOK) != expected) throw new AssertionError(target);
    }

    public static void main(String[] args) {
        if (args.length > 1 || (args.length == 1 && !"--launcher".equals(args[0]))) {
            throw new IllegalArgumentException("Expected --launcher or no arguments");
        }
        if (WindowHookTest.class.getResource("/org/lwjgl/glfw/GLFW.class") == null) {
            throw new AssertionError("Missing GLFW test library");
        }
        final boolean android = System.getenv("ANDROID_ROOT") != null && System.getenv("ANDROID_DATA") != null;
        check(Desktop.class.getName(), !android);
        check(Launcher.class.getName(), false);
        check(Incompatible.class.getName(), false);
        check("missing.GLFW", false);
        check("org.lwjgl.glfw.GLFW", !android && args.length == 0);
        if (!PLUGIN.shouldApplyMixin("missing.GLFW", "other.CameraMixin")) throw new AssertionError("unrelated mixin");
        System.setProperty("rte.disableMixins", "CameraMixin, GLFWMixin");
        check(Desktop.class.getName(), false);
        System.out.println("Window hook selection OK");
    }
}
