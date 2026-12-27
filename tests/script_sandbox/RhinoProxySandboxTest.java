import cn.jstxjf_.rte.scripting.ScriptClassPolicy;
import cn.jstxjf_.rte.scripting.engine.RhinoScriptBackend;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ScriptableObject;
import org.mtr.simulated.StationData;

import java.util.function.Predicate;

public final class RhinoProxySandboxTest {

    private static int failures;

    public static void main(String[] args) {
        System.out.println("proxy class: " + StationData.connectingStations().getClass().getName());
        final String script = "var result = ''; StationData.connectingStations().forEach(function (s) { result += s; });";
        final Predicate<String> before = name -> ScriptClassPolicy.allowed(name) && !name.contains("$Proxy");
        final Object blocked = run(before, script);
        System.out.println("previous policy: " + blocked);
        checkTrue("previous policy reproduces the issue 8 error",
            blocked instanceof Exception && String.valueOf(((Exception) blocked).getMessage()).contains("is prohibited"));
        final Object after = run(ScriptClassPolicy::allowed, script);
        checkTrue("current policy iterates the proxy set, got " + after, "ab".equals(after));
        checkTrue("current policy still blocks java.lang.Runtime",
            run(ScriptClassPolicy::allowed, "var result = String(java.lang.Runtime.getRuntime());") instanceof Exception);
        checkTrue("current policy still blocks java.io.File",
            run(ScriptClassPolicy::allowed, "var result = String(new java.io.File('x').exists());") instanceof Exception);
        checkTrue("current policy still blocks reflection through the proxy",
            run(ScriptClassPolicy::allowed, "var result = String(StationData.connectingStations().getClass().getClassLoader());") instanceof Exception);
        checkTrue("scripts can log through console",
            "a 1|[error] b".equals(run(ScriptClassPolicy::allowed, "var out = []; var print = function (text) { out.push(text); };"
                + cn.jstxjf_.rte.scripting.ScriptConsole.SOURCE + "console.log('a', 1); console.error('b'); var result = out.join('|');")));
        if (failures > 0) {
            System.out.println("RhinoProxySandboxTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("RhinoProxySandboxTest OK");
    }

    private static Object run(Predicate<String> filter, String source) {
        final RhinoScriptBackend backend = new RhinoScriptBackend(filter);
        try {
            backend.bindClass("StationData", StationData.class);
            backend.eval(source, "mtr_util.js");
            Context.enter();
            try {
                return Context.toString(ScriptableObject.getProperty(backend.topScope(), "result"));
            } finally {
                Context.exit();
            }
        } catch (Exception e) {
            return e;
        }
    }

    private static void checkTrue(String name, boolean value) {
        System.out.println((value ? "PASS " : "FAIL ") + name);
        if (!value) {
            failures++;
        }
    }
}
