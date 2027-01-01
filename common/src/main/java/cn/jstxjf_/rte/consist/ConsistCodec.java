package cn.jstxjf_.rte.consist;

import cn.jstxjf_.rte.physics.HandleState;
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
            for (int i = 0; i < consist.cars().size(); i++) {
                final ConsistWorld.Car car = consist.cars().get(i);
                final JsonObject carJson = new JsonObject();
                carJson.addProperty("type", car.type());
                carJson.addProperty("length", car.length());
                carJson.addProperty("mass", car.mass());
                carJson.addProperty("powered", car.powered());
                carJson.addProperty("siding", car.sidingId());
                carJson.addProperty("index", car.carIndex());
                carJson.addProperty("reversed", consist.carIdentity(i).reversed());
                if (!car.parts().isEmpty()) {
                    final JsonObject parts = new JsonObject();
                    car.parts().forEach(parts::addProperty);
                    carJson.add("parts", parts);
                }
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
            final JsonObject handle = new JsonObject();
            handle.addProperty("expert", consist.handle().expert());
            handle.addProperty("power", consist.handle().power());
            handle.addProperty("brake", consist.handle().brake());
            handle.addProperty("emergency", consist.handle().emergency());
            json.add("handle", handle);
            json.addProperty("cylinder", consist.cylinder());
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
                    final java.util.Map<String, Double> parts = new java.util.LinkedHashMap<>();
                    if (car.has("parts") && car.get("parts").isJsonObject()) {
                        for (final java.util.Map.Entry<String, JsonElement> part : car.getAsJsonObject("parts").entrySet()) {
                            if (part.getValue().isJsonPrimitive() && part.getValue().getAsJsonPrimitive().isNumber()) {
                                PartRules.apply(parts, part.getKey(), part.getValue().getAsDouble());
                            }
                        }
                    }
                    cars.add(new ConsistWorld.Car(car.get("type").getAsString(), car.get("length").getAsDouble(), car.get("mass").getAsDouble(), car.get("powered").getAsBoolean(),
                        car.has("siding") ? car.get("siding").getAsLong() : 0, car.has("index") ? car.get("index").getAsInt() : -1, parts));
                }
                if (cars.isEmpty()) {
                    continue;
                }
                final ConsistWorld.FreeConsist consist = world.add(json.get("id").getAsLong(), cars,
                    new TrackLocation(json.get("segment").getAsString(), json.get("offset").getAsDouble(), json.get("forward").getAsBoolean()),
                    json.get("speed").getAsDouble(),
                    new ConsistWorld.Traits(json.get("traction").getAsDouble(), json.get("powerPerCar").getAsDouble(), json.get("serviceBrake").getAsDouble(), json.get("emergencyBrake").getAsDouble()));
                for (int i = 0; i < cars.size(); i++) {
                    final JsonObject carJson = json.getAsJsonArray("cars").get(i).getAsJsonObject();
                    consist.restoreCarOrientation(i, carJson.has("reversed") && carJson.get("reversed").getAsBoolean());
                }
                final ConsistWorld.Traits traits = consist.traits();
                if (json.has("handle")) {
                    final JsonObject handle = json.getAsJsonObject("handle");
                    consist.setHandle(new HandleState(handle.get("expert").getAsBoolean(), handle.get("power").getAsDouble(),
                        handle.get("brake").getAsDouble(), handle.get("emergency").getAsBoolean()));
                    consist.setAppliedPower(json.get("power").getAsDouble());
                    consist.setCylinder(json.has("cylinder") ? json.get("cylinder").getAsDouble() : 0);
                } else {
                    final HandleState legacy = HandleState.fromLegacy(json.get("power").getAsDouble(), json.get("brake").getAsDouble(),
                        traits.serviceBrake(), traits.emergencyBrake());
                    consist.setHandle(legacy);
                    consist.setAppliedPower(legacy.power());
                    consist.setCylinder(legacy.emergency() ? 1 : legacy.brake());
                }
                consist.setDirection(json.has("direction") ? json.get("direction").getAsInt() : 1);
            } catch (RuntimeException ignored) {
            }
        }
    }
}
