package cn.jstxjf_.rte.scripting;

import java.util.Set;

public final class ScriptClassPolicy {

    private static final Set<String> ALLOWED_PACKAGES = Set.of(
        "java.awt", "java.util", "java.text", "java.time", "java.math", "mtr",
        "cn.jstxjf_.rte.scripting.compat", "me.shedaniel.clothconfig2."
    );

    private static final Set<String> ALLOWED_CLASSES = Set.of(
        "java.lang.Boolean", "java.lang.Byte", "java.lang.Short", "java.lang.Integer",
        "java.lang.Long", "java.lang.Float", "java.lang.Double", "java.lang.Character",
        "java.lang.String", "java.lang.CharSequence", "java.lang.Number", "java.lang.Object",
        "java.lang.Math", "java.lang.StrictMath", "java.lang.StringBuilder",
        "java.lang.Iterable", "java.lang.Comparable", "java.lang.Enum",
        "java.lang.Exception", "java.lang.RuntimeException",
        "java.lang.IllegalArgumentException", "java.lang.IllegalStateException"
    );

    private static final java.util.regex.Pattern DYNAMIC_PROXY = java.util.regex.Pattern.compile("(jdk\\.proxy\\d+|com\\.sun\\.proxy)\\.\\$Proxy\\d+");

    private ScriptClassPolicy() {
    }

    public static boolean allowed(String className) {
        if (className == null) {
            return false;
        }
        if (ALLOWED_CLASSES.contains(className) || DYNAMIC_PROXY.matcher(className).matches()) {
            return true;
        }
        for (final String allowedPackage : ALLOWED_PACKAGES) {
            if (className.startsWith(allowedPackage)) {
                return true;
            }
        }
        return false;
    }
}
