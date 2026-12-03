package cn.jstxjf_.rte.scripting.engine;

public final class GraalAvailability {

    private GraalAvailability() {
    }

    public static boolean isUsable() {
        return false;
    }

    public static String reason() {
        return "this build does not bundle GraalJS";
    }
}
