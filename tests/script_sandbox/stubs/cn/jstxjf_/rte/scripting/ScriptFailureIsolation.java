package cn.jstxjf_.rte.scripting;

public final class ScriptFailureIsolation {

    public static boolean shouldSkip(Object function) {
        return false;
    }

    public static void noteSuccess(Object function) {
    }

    public static void noteTimeout(Object function, long limitMillis, String stack) {
    }

    public static void note(Object function, Exception e) {
        throw new RuntimeException(e);
    }
}
