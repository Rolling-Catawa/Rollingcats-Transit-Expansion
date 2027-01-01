package dev.architectury.platform;
public class Platform {
    public static boolean present = true;
    public static boolean fail;
    public static String onlyId;
    public static boolean isModLoaded(String id) { if (fail) throw new IllegalStateException("loader not ready"); return present && (onlyId == null || onlyId.equals(id)); }
}
