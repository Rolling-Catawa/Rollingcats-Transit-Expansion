package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.physics.TrackGeometry;
import cn.jstxjf_.rte.physics.TrainDynamics;
import cn.jstxjf_.rte.physics.TrainPhysicsProfile;
import org.mtr.core.data.Data;
import org.mtr.core.data.PathData;
import org.mtr.core.data.VehicleExtraData;
import org.mtr.core.tool.Utilities;
import org.mtr.core.tool.Vector;

import java.util.List;

public final class ManualDrivingPhysics {

    private static final double MILLIS_PER_SECOND = 1000;
    private static final double MTR_ACCELERATION_TO_SI = 1e6;
    private static final double GRADE_SPAN = 10;
    private static final int MTR_FULL_NOTCH = 7;

    private ManualDrivingPhysics() {
    }

    public static double nextSpeed(VehicleExtraData extraData, Data data, double speed, double railProgress, long millisElapsed) {
        final List<PathData> path = extraData.immutablePath;
        final int multiplier = Math.max(1, cn.jstxjf_.rte.RTEConfig.manualNotchMultiplier);
        final int fullNotch = MTR_FULL_NOTCH * multiplier;
        final double maxSpeed = extraData.getMaxManualSpeed() * MILLIS_PER_SECOND;
        final TrainPhysicsProfile.Resolved resolved = TrainPhysicsStore.get(extraData.getSidingId()).resolve(
            extraData.immutableVehicleCars.size(), extraData.getTotalVehicleLength(),
            extraData.getAcceleration() * MTR_ACCELERATION_TO_SI, extraData.getDeceleration() * MTR_ACCELERATION_TO_SI, maxSpeed);
        final int level = extraData.getPowerLevel();
        final double powerShare = level > 0 ? Math.min(1, level / (double) fullNotch) : 0;
        final double brake = level >= 0 ? 0 : level < -fullNotch ? resolved.emergencyBrake() : resolved.serviceBrake() * Math.min(1, -level / (double) fullNotch);

        final double[] geometry = geometry(path, data, railProgress - extraData.getTotalVehicleLength() / 2);
        final double next = TrainDynamics.step(resolved.consist(), speed * MILLIS_PER_SECOND, powerShare, brake, geometry[0], geometry[1], millisElapsed / MILLIS_PER_SECOND);
        return Math.max(0, Math.min(next, Math.max(maxSpeed, speed * MILLIS_PER_SECOND))) / MILLIS_PER_SECOND;
    }

    public static double[] geometry(List<PathData> path, Data data, double distance) {
        if (path.isEmpty()) {
            return new double[]{0, TrackGeometry.STRAIGHT};
        }
        final Vector behind = position(path, data, distance - GRADE_SPAN);
        final Vector centre = position(path, data, distance);
        final Vector ahead = position(path, data, distance + GRADE_SPAN);
        if (behind == null || centre == null || ahead == null) {
            return new double[]{0, TrackGeometry.STRAIGHT};
        }
        return new double[]{
            TrackGeometry.grade(behind.x(), behind.y(), behind.z(), ahead.x(), ahead.y(), ahead.z()),
            TrackGeometry.radius(behind.x(), behind.z(), centre.x(), centre.z(), ahead.x(), ahead.z())
        };
    }

    private static Vector position(List<PathData> path, Data data, double distance) {
        final double clamped = Math.max(path.get(0).getStartDistance(), Math.min(distance, path.get(path.size() - 1).getEndDistance()));
        final int index = Math.max(0, Math.min(path.size() - 1, Utilities.getIndexFromConditionalList(path, clamped)));
        final PathData pathData = path.get(index);
        try {
            //#if MC>=12101
            return pathData.getPositionAndTiltAngle(data, clamped - pathData.getStartDistance()).position();
            //#else
            return pathData.getPosition(clamped - pathData.getStartDistance());
            //#endif
        } catch (RuntimeException e) {
            return null;
        }
    }
}
