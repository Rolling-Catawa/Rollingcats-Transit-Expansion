package cn.jstxjf_.rte.compat;

import cn.jstxjf_.rte.mixin.SidingAccessor;
import org.mtr.core.data.Siding;
import org.mtr.core.data.Vehicle;

import java.util.Collection;

public final class SidingCompat {

    private SidingCompat() {
    }

    public static Collection<Vehicle> vehicles(Siding siding) {
        //#if MC>=12101
        //$$ return ((SidingAccessor) (Object) siding).rte$getVehicleIdMap().values();
        //#else
        return ((SidingAccessor) (Object) siding).rte$getVehicles();
        //#endif
    }

    public static boolean remove(Siding siding, Vehicle vehicle) {
        if (siding == null) {
            return false;
        }
        //#if MC>=12101
        //$$ return ((SidingAccessor) (Object) siding).rte$getVehicleIdMap().remove(vehicle.getId()) != null;
        //#else
        return ((SidingAccessor) (Object) siding).rte$getVehicles().remove(vehicle);
        //#endif
    }

    public static void add(Siding siding, Vehicle vehicle) {
        //#if MC>=12101
        //$$ ((SidingAccessor) (Object) siding).rte$getVehicleIdMap().put(vehicle.getId(), vehicle);
        //#else
        ((SidingAccessor) (Object) siding).rte$getVehicles().add(vehicle);
        //#endif
    }
}
