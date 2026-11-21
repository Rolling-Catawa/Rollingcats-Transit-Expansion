import cn.jstxjf_.rte.web.core.MapSnapshot;
import cn.jstxjf_.rte.web.core.SnapshotStore;

import java.util.List;

public class SnapshotStoreTest {

    public static void main(String[] args) throws Exception {
        final SnapshotStore store = new SnapshotStore();
        final MapSnapshot empty = store.get("a");
        check(empty.version() == 0, "empty version is zero");
        check(empty.dimension().equals("a"), "empty keeps dimension");
        check(empty.rails().isEmpty() && empty.stations().isEmpty() && empty.depots().isEmpty(), "empty lists");
        check(empty.platforms().isEmpty() && empty.sidings().isEmpty() && empty.routes().isEmpty(), "empty saved rails and routes");

        store.publish(snapshot("a", 2));
        store.publish(snapshot("a", 1));
        check(store.get("a").version() == 2, "older version ignored");

        store.publish(snapshot("b", 1));
        check(store.dimensions().equals(List.of("a", "b")), "dimensions sorted");

        store.clear();
        check(store.dimensions().isEmpty(), "clear removes dimensions");
        check(store.get("a").version() == 0, "clear resets snapshots");

        final SnapshotStore concurrent = new SnapshotStore();
        final Thread first = new Thread(() -> {
            for (int i = 1; i <= 1000; i++) {
                concurrent.publish(snapshot("c", i * 2L));
            }
        });
        final Thread second = new Thread(() -> {
            for (int i = 1; i <= 1000; i++) {
                concurrent.publish(snapshot("c", i * 2L + 1));
            }
        });
        first.start();
        second.start();
        first.join();
        second.join();
        check(concurrent.get("c").version() == 2001, "concurrent publish keeps the highest version");
        final double[][] lods = {{0, 0, 0, 1, 0, 1}, {0, 0, 0, 1, 0, 1}, {0, 0, 0, 1, 0, 1}, {0, 0, 0, 1, 0, 1}};
        final MapSnapshot.RailShape rail = new MapSnapshot.RailShape("r", "BRICKS", 80, false, "TRAIN", 0, 0, 1, 1, lods);
        final MapSnapshot base = new MapSnapshot("d", 3, 100, List.of(rail), List.of(), List.of(), List.of(), List.of(), List.of());
        final MapSnapshot sameLater = new MapSnapshot("d", 9, 900, List.of(rail), List.of(), List.of(), List.of(), List.of(), List.of());
        check(base.sameContent(sameLater), "version and build time do not count as content");
        final MapSnapshot.RailShape copied = new MapSnapshot.RailShape("r", "BRICKS", 80, false, "TRAIN", 0, 0, 1, 1, lods.clone());
        check(!base.sameContent(new MapSnapshot("d", 3, 100, List.of(copied), List.of(), List.of(), List.of(), List.of(), List.of())), "different geometry arrays count as changed");
        check(!base.sameContent(new MapSnapshot("d", 3, 100, List.of(), List.of(), List.of(), List.of(), List.of(), List.of())), "removed rail counts as changed");
        check(!base.sameContent(new MapSnapshot("d", 3, 100, List.of(rail), List.of(), List.of(), List.of(), List.of(), List.of(), java.util.Map.of("r", 1))), "changed route colours count as changed");
        check(!base.sameContent(null), "null is different");
        System.out.println("SnapshotStoreTest passed");
    }

    private static MapSnapshot snapshot(String dimension, long version) {
        return new MapSnapshot(dimension, version, 0, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
