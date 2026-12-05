import cn.jstxjf_.rte.scripting.ScriptClassPolicy;

public final class ScriptClassPolicyTest {

    private static int failures;

    public static void main(String[] args) {
        check("whitelisted class", ScriptClassPolicy.allowed("java.lang.String"));
        check("whitelisted package", ScriptClassPolicy.allowed("java.util.ArrayList"));
        check("mtr package", ScriptClassPolicy.allowed("mtr.data.Route"));
        check("modern dynamic proxy", ScriptClassPolicy.allowed("jdk.proxy1.$Proxy97"));
        check("other proxy module", ScriptClassPolicy.allowed("jdk.proxy3.$Proxy12"));
        check("legacy dynamic proxy", ScriptClassPolicy.allowed("com.sun.proxy.$Proxy5"));
        check("runtime still blocked", !ScriptClassPolicy.allowed("java.lang.Runtime"));
        check("process builder blocked", !ScriptClassPolicy.allowed("java.lang.ProcessBuilder"));
        check("reflection blocked", !ScriptClassPolicy.allowed("java.lang.reflect.Method"));
        check("file io blocked", !ScriptClassPolicy.allowed("java.io.File"));
        check("lookalike proxy package blocked", !ScriptClassPolicy.allowed("jdk.proxyless.Evil"));
        check("jdk internals blocked", !ScriptClassPolicy.allowed("jdk.internal.misc.Unsafe"));
        check("cloth config api", ScriptClassPolicy.allowed("me.shedaniel.clothconfig2.api.ConfigBuilder"));
        check("cloth lookalike blocked", !ScriptClassPolicy.allowed("me.shedaniel.clothconfig2evil.Payload"));
        check("null blocked", !ScriptClassPolicy.allowed(null));
        if (failures > 0) {
            System.out.println("ScriptClassPolicyTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("ScriptClassPolicyTest OK");
    }

    private static void check(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
