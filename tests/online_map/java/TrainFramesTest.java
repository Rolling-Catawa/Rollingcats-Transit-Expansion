import cn.jstxjf_.rte.web.core.BoundingBox;
import cn.jstxjf_.rte.web.core.TrainFrames;
import cn.jstxjf_.rte.web.core.TrainSnapshot;
import org.mtr.libraries.com.google.gson.JsonArray;
import org.mtr.libraries.com.google.gson.JsonObject;
import org.mtr.libraries.com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TrainFramesTest {

    public static void main(String[] args) {
        final TrainSnapshot.Train near = train("near", 0xFF0000, 5, 5);
        final TrainSnapshot.Train far = train("far", 0x00FF00, 500, 500);
        final TrainSnapshot.Train middle = train("middle", 0x0000FF, 40, 40);
        final TrainSnapshot snapshot = new TrainSnapshot("d", 1, List.of(far, near, middle));
        final BoundingBox box = BoundingBox.parse("-50,-50,50,50").orElseThrow();
        final List<TrainSnapshot.Train> inside = TrainFrames.select(snapshot, box, TrainFrames.MAX_TRAINS);
        check(inside.size() == 2 && !inside.contains(far), "only trains inside the viewport");
        final List<TrainSnapshot.Train> limited = TrainFrames.select(snapshot, BoundingBox.parse("-1000,-1000,1000,1000").orElseThrow(), 2);
        check(limited.size() == 2 && limited.get(0) == near && limited.get(1) == middle, "closest trains kept first");
        check(TrainFrames.MAX_TRAINS == 500, "train limit");

        final Map<String, String> sent = new HashMap<>();
        final String first = TrainFrames.meta(List.of(near), sent, id -> 7);
        final JsonObject meta = JsonParser.parseString(first).getAsJsonObject();
        final JsonObject entry = meta.getAsJsonArray("trains").get(0).getAsJsonObject();
        check(entry.get("n").getAsInt() == 7 && entry.get("id").getAsString().equals("near"), "meta index and id");
        check(entry.get("color").getAsInt() == 0xFF0000 && entry.getAsJsonArray("cars").size() == 2, "meta colour and cars");
        check(TrainFrames.meta(List.of(near), sent, id -> 7).isEmpty(), "unchanged train not resent");
        check(!TrainFrames.meta(List.of(train("near", 0x123456, 5, 5)), sent, id -> 7).isEmpty(), "changed colour resent");
        check(!TrainFrames.meta(List.of(near), sent, id -> 7).isEmpty(), "colour changed back is resent");

        final JsonObject positions = JsonParser.parseString(TrainFrames.positions(List.of(near), 1234, id -> 7)).getAsJsonObject();
        check(positions.get("t").getAsLong() == 1234, "frame time");
        final JsonArray row = positions.getAsJsonArray("v").get(0).getAsJsonArray();
        check(row.get(0).getAsInt() == 7, "row index");
        check(row.get(1).getAsInt() == 452, "speed in tenths of km/h");
        check(row.get(2).getAsInt() == 0, "not dwelling");
        check(row.get(3).getAsInt() == 51 && row.get(4).getAsInt() == 50 && row.get(5).getAsInt() == 785, "first car tenths and milliradians");
        check(row.size() == 3 + 2 * 3, "three values per car");
        check(positions.getAsJsonArray("h").size() == 1 && positions.getAsJsonArray("h").get(0).getAsInt() == 640, "a level train sends one height in tenths");
        final TrainSnapshot.Train ramp = new TrainSnapshot.Train("ramp", "R1", 1, "Line 1", "Dest", "Next", "TRAIN", 10, false,
            List.of(new TrainSnapshot.Car("mtr:a", 0, 64, 0, 0, 20, 3), new TrainSnapshot.Car("mtr:b", 20, 62.5, 0, 0, 20, 3)));
        final JsonArray rampHeights = JsonParser.parseString(TrainFrames.positions(List.of(ramp), 1, id -> 0)).getAsJsonObject().getAsJsonArray("h").get(0).getAsJsonArray();
        check(rampHeights.size() == 2 && rampHeights.get(0).getAsInt() == 640 && rampHeights.get(1).getAsInt() == 625, "a train on a slope sends one height per car");

        final List<TrainSnapshot.Train> many = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            final List<TrainSnapshot.Car> cars = new ArrayList<>();
            for (int c = 0; c < 8; c++) {
                cars.add(new TrainSnapshot.Car("mtr:car", 12345.678 + c * 20, 64, -23456.789, -3.14159, 20, 3));
            }
            many.add(new TrainSnapshot.Train("ID" + i, "R", 1, "n", "d", "s", "TRAIN", 123.45, false, cars));
        }
        final int size = TrainFrames.positions(many, System.currentTimeMillis(), id -> Integer.parseInt(id.substring(2))).length();
        check(size < 20000, "100 trains of 8 cars fit in 20000 bytes, was " + size);
        System.out.println("TrainFramesTest passed");
    }

    private static TrainSnapshot.Train train(String id, int color, double x, double z) {
        return new TrainSnapshot.Train(id, "R1", color, "Line 1", "Dest", "Next", "TRAIN", 45.24, false,
            List.of(new TrainSnapshot.Car("mtr:a", x + 0.1, 64, z, 0.7854, 20, 3), new TrainSnapshot.Car("mtr:b", x - 20, 64, z, 0.7854, 20, 3)));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
