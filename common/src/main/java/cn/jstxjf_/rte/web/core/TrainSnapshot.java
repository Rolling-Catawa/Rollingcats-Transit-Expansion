package cn.jstxjf_.rte.web.core;

import java.util.List;

public record TrainSnapshot(String dimension, long builtAtMillis, List<Train> trains) {

    public static TrainSnapshot empty(String dimension) {
        return new TrainSnapshot(dimension, 0, List.of());
    }

    public static Car carFromBogies(String vehicleId, double length, double width, double[] points) {
        final int count = points.length / 3;
        double x = 0;
        double y = 0;
        double z = 0;
        for (int i = 0; i < count; i++) {
            x += points[i * 3];
            y += points[i * 3 + 1];
            z += points[i * 3 + 2];
        }
        if (count > 0) {
            x /= count;
            y /= count;
            z /= count;
        }
        double yaw = 0;
        if (count >= 2) {
            final double dx = points[(count - 1) * 3] - points[0];
            final double dz = points[(count - 1) * 3 + 2] - points[2];
            if (dx != 0 || dz != 0) {
                yaw = Math.atan2(dz, dx);
            }
        }
        return new Car(vehicleId, x, y, z, yaw, length, width);
    }

    public record Train(String id, String routeId, int color, String routeName, String destination, String nextStation,
                        String mode, double speedKph, boolean dwelling, List<Car> cars, String depotId, int flags, double limitKph) {

        public Train(String id, String routeId, int color, String routeName, String destination, String nextStation,
                     String mode, double speedKph, boolean dwelling, List<Car> cars) {
            this(id, routeId, color, routeName, destination, nextStation, mode, speedKph, dwelling, cars, "", 0, Double.NaN);
        }

        public int status() {
            return (dwelling ? DispatchState.FLAG_DWELLING : 0) | flags;
        }
    }

    public record Car(String vehicleId, double x, double y, double z, double yaw, double length, double width) {
    }
}
