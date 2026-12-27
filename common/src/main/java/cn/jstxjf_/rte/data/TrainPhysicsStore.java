package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.physics.TrainPhysicsProfile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class TrainPhysicsStore {

    private static volatile Map<Long, TrainPhysicsProfile> profiles = Map.of();
    private static volatile boolean enabled = true;
    private static Path storagePath;

    private TrainPhysicsStore() {
    }

    public static TrainPhysicsProfile get(long sidingId) {
        return profiles.getOrDefault(sidingId, TrainPhysicsProfile.AUTO);
    }

    public static boolean enabled() {
        return enabled;
    }

    public static String json() {
        return TrainPhysicsProfile.bookToJson(profiles);
    }

    public static synchronized void set(long sidingId, TrainPhysicsProfile profile) {
        final Map<Long, TrainPhysicsProfile> next = new HashMap<>(profiles);
        final TrainPhysicsProfile clean = profile.sanitized();
        if (clean.equals(TrainPhysicsProfile.AUTO)) {
            next.remove(sidingId);
        } else {
            next.put(sidingId, clean);
        }
        profiles = Map.copyOf(next);
    }

    public static synchronized void replace(boolean enabledFlag, String json) {
        enabled = enabledFlag;
        profiles = Map.copyOf(TrainPhysicsProfile.bookFromJson(json));
    }

    public static synchronized void bindStorage(Path path, boolean enabledFlag) {
        storagePath = path;
        enabled = enabledFlag;
        try {
            profiles = Files.exists(path) ? Map.copyOf(TrainPhysicsProfile.bookFromJson(Files.readString(path))) : Map.of();
        } catch (Exception e) {
            RTE.LOGGER.warn("Failed loading train physics settings:", e);
            profiles = Map.of();
        }
    }

    public static synchronized void save() {
        if (storagePath == null) {
            return;
        }
        try {
            cn.jstxjf_.rte.util.AtomicFileWriter.writeString(storagePath, json());
        } catch (Exception e) {
            RTE.LOGGER.warn("Failed saving train physics settings:", e);
        }
    }
}
