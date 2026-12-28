import cn.jstxjf_.rte.data.GangwayMovementFrame;

import java.util.ArrayList;
import java.util.List;

public final class GangwayMovementFrameTest {
    private final GangwayMovementFrame frame = new GangwayMovementFrame();
    private final List<String> steps = new ArrayList<>();
    private long vehicle = 1;
    private int car;
    private boolean crossing;

    private void visit(int index, boolean connected, Runnable transition) {
        frame.move(16, vehicle, index, connected, () -> vehicle, () -> car, () -> crossing, elapsed -> {
            if (car != index) {
                return;
            }
            steps.add(index + ":" + elapsed);
            if (elapsed > 0) {
                transition.run();
            }
        });
    }

    private void expect(String... expected) {
        if (!steps.equals(List.of(expected))) {
            throw new AssertionError("Expected " + List.of(expected) + ", got " + steps);
        }
        steps.clear();
        frame.reset();
    }

    private void run() {
        visit(0, false, () -> { car++; crossing = true; });
        visit(1, true, () -> { throw new AssertionError("movement repeated"); });
        expect("0:16", "1:0");

        visit(1, true, () -> crossing = false);
        expect("1:16", "1:0");
        visit(1, true, () -> crossing = true);
        expect("1:16", "1:0");
        visit(0, false, () -> {});
        visit(1, true, () -> { car--; crossing = false; });
        expect("1:16", "0:0");

        visit(0, false, () -> {});
        expect("0:16");
        visit(0, false, () -> crossing = true);
        expect("0:16");
        visit(0, false, () -> { crossing = false; vehicle = 0; });
        expect("0:16");

        vehicle = 2;
        visit(0, false, () -> { car++; crossing = true; });
        frame.reset();
        visit(1, true, () -> {});
        expect("0:16", "1:16");

        visit(0, false, () -> {});
        vehicle = 3;
        visit(1, true, () -> { car--; crossing = false; });
        expect("1:16");
    }

    public static void main(String[] args) {
        new GangwayMovementFrameTest().run();
        System.out.println("GangwayMovementFrameTest OK");
    }
}
