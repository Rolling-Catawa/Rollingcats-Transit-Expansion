package org.mtr.mod.data;

import java.util.List;

public final class VehicleExtension {

    public ExtraData vehicleExtraData;

    public static final class ExtraData {

        public List<Car> immutableVehicleCars;
    }

    public static final class Car {

        public String getVehicleId() {
            return "";
        }
    }
}
