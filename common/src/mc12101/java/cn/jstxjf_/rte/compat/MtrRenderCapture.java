package cn.jstxjf_.rte.compat;

import org.mtr.data.VehicleExtension;
import org.mtr.render.PositionAndRotation;
import org.mtr.render.StoredMatrixTransformations;

import java.lang.reflect.Field;

public final class MtrRenderCapture {

    private static VehicleExtension vehicle;
    private static int carNumber = -1;
    private static PositionAndRotation absolute;
    private static PositionAndRotation render;
    private static Field useDefaultOffsetField;
    private static boolean useDefaultOffsetFailed;

    private MtrRenderCapture() {
    }

    public static void begin(StoredMatrixTransformations transformations, VehicleExtension currentVehicle, int currentCar,
                             PositionAndRotation currentAbsolute, PositionAndRotation currentRender) {
        vehicle = currentVehicle;
        carNumber = currentCar;
        absolute = currentAbsolute;
        render = usesDefaultOffset(transformations) ? currentRender : null;
    }

    public static void end() {
        vehicle = null;
        carNumber = -1;
        absolute = null;
        render = null;
    }

    public static int currentCar() {
        return carNumber;
    }

    public static PositionAndRotation absoluteFor(VehicleExtension currentVehicle, int currentCar) {
        return currentVehicle == vehicle && currentCar == carNumber ? absolute : null;
    }

    public static PositionAndRotation renderFor(VehicleExtension currentVehicle, int currentCar) {
        return currentVehicle == vehicle && currentCar == carNumber ? render : null;
    }

    private static boolean usesDefaultOffset(StoredMatrixTransformations transformations) {
        if (transformations == null || useDefaultOffsetFailed) {
            return false;
        }
        try {
            if (useDefaultOffsetField == null) {
                useDefaultOffsetField = StoredMatrixTransformations.class.getDeclaredField("useDefaultOffset");
                useDefaultOffsetField.setAccessible(true);
            }
            return useDefaultOffsetField.getBoolean(transformations);
        } catch (Throwable e) {
            useDefaultOffsetFailed = true;
            return false;
        }
    }
}
