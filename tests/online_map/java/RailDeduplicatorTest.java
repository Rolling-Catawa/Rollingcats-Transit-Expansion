import cn.jstxjf_.rte.web.core.RailDeduplicator;

public class RailDeduplicatorTest {

    public static void main(String[] args) {
        check(RailDeduplicator.key(1, 2, 3, 4, 5, 6).equals(RailDeduplicator.key(4, 5, 6, 1, 2, 3)), "direction independent");
        check(!RailDeduplicator.key(1, 2, 3, 4, 5, 6).equals(RailDeduplicator.key(1, 2, 3, 4, 5, 7)), "different end differs");
        check(!RailDeduplicator.key(1, 23, 4, 5, 6, 7).equals(RailDeduplicator.key(12, 3, 4, 5, 6, 7)), "no ambiguous concatenation");
        System.out.println("RailDeduplicatorTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
