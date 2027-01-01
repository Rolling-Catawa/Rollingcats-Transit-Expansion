package cn.jstxjf_.rte.data;

public final class GangwayPolicy {
    public static boolean isLegacyFormat(String id) {
        return id != null && id.startsWith("mtr_custom_train_");
    }
}
