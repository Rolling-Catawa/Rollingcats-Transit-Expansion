package cn.jstxjf_.rte.consist;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

public final class ConsistCodec {

    private ConsistCodec() {
    }

    public static String toJson(ConsistWorld world) {
        final JsonArray array = new JsonArray();
        for (final ConsistWorld.FreeConsist consist : world.consists()) {
            final JsonObject json = new JsonObject();
            json.addProperty("id", consist.id());
            final JsonArray cars = new JsonArray();
            for (final ConsistWorld.Car car : consist.cars()) {
                final JsonObject carJson = new JsonObject();
                carJson.addProperty("type", car.type());
                carJson.addProperty("length", car.length());
                carJson.addProperty("mass", car.mass());
                carJson.addProperty("powered", car.powered());
                carJson.addProperty("siding", car.sidingId());
                carJson.addProperty("index", car.carIndex());
                cars.add(carJson);
            }
            json.add("cars", cars);
            json.addProperty("segment", consist.front().segment());
            json.addProperty("offset", consist.front().offset());
            json.addProperty("forward", consist.front().forward());
            json.addProperty("speed", consist.speed());
            json.addProperty("power", consist.powerShare());
            json.addProperty("brake", consist.brake());
            json.addProperty("direction", consist.direction());
            final ConsistWorld.Traits traits = consist.traits();
            json.addProperty("traction", traits.tractionPerPoweredCar());
            json.addProperty("powerPerCar", traits.powerPerPoweredCar());
            json.addProperty("serviceBrake", traits.serviceBrake());
            json.addProperty("emergencyBrake", traits.emergencyBrake());
            array.add(json);
        }
        return array.toString();
    }

    public static void restore(ConsistWorld world, String text) {
        final JsonArray array;
        try {
            array = JsonParser.parseString(text).getAsJsonArray();
        } catch (RuntimeException e) {
            return;
        }
        for (final JsonElement element : array) {
            try {
                final JsonObject json = element.getAsJsonObject();
                final List<ConsistWorld.Car> cars = new ArrayList<>();
                for (final JsonElement carElement : json.getAsJsonArray("cars")) {
                    final JsonObject car = carElement.getAsJsonObject();
                    cars.add(new ConsistWorld.Car(car.get("type").getAsString(), car.get("length").getAsDouble(), car.get("mass").getAsDouble(), car.get("powered").getAsBoolean(),
                        car.has("siding") ? car.get("siding").getAsLong() : 0, car.has("index") ? car.get("index").getAsInt() : -1));
                }
                if (cars.isEmpty()) {
                    continue;
                }
                final ConsistWorld.FreeConsist consist = world.add(json.get("id").getAsLong(), cars,
                    new TrackLocation(json.get("segment").getAsString(), json.get("offset").getAsDouble(), json.get("forward").getAsBoolean()),
                    json.get("speed").getAsDouble(),
                    new ConsistWorld.Traits(json.get("traction").getAsDouble(), json.get("powerPerCar").getAsDouble(), json.get("serviceBrake").getAsDouble(), json.get("emergencyBrake").getAsDouble()));
                consist.setPower(json.get("power").getAsDouble());
                consist.setBrake(json.get("brake").getAsDouble());
                consist.setDirection(json.has("direction") ? json.get("direction").getAsInt() : 1);
            } catch (RuntimeException ignored) {
            }
        }
    }
}
