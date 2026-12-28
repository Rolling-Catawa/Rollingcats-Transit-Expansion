import cn.jstxjf_.rte.scripting.util.ScriptScreenGate;

public final class ScriptScreenGateTest {

    private static int failures;

    public static void main(String[] args) {
        final ScriptScreenGate gate = new ScriptScreenGate();
        check("closed before any interaction", !gate.mayOpen(10_000));
        gate.noteInteraction(10_000);
        check("open right after the player uses something", gate.mayOpen(10_000));
        check("open while the async script catches up", gate.mayOpen(10_000 + ScriptScreenGate.WINDOW_MILLIS));
        check("closed once the window has passed", !gate.mayOpen(10_001 + ScriptScreenGate.WINDOW_MILLIS));
        check("closed for timestamps before the interaction", !gate.mayOpen(9_999));
        gate.consume();
        check("one interaction opens one screen", !gate.mayOpen(10_500));
        if (failures > 0) {
            System.out.println("ScriptScreenGateTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("ScriptScreenGateTest OK");
    }

    private static void check(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
