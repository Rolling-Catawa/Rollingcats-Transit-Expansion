package cn.jstxjf_.rte.render;

public final class RailReadoutTest {
    private static int reads;

    public static void main(String[] args) {
        var cache = new RailReadoutCache<Object, Integer>();
        var rail = new Object();
        var language = new Object();
        for (int tick = 0; tick < 10; tick++) {
            for (int frame = 0; frame < 20; frame++) {
                expect(cache, rail, language, tick, 5, 1 + tick / 5);
            }
        }
        rail = new Object();
        expect(cache, rail, language, 9, 5, 3);
        language = new Object();
        expect(cache, rail, language, 9, 5, 4);
        expect(cache, rail, language, 9, 1, 5);
        expect(cache, rail, language, 10, 1, 6);
        expect(cache, rail, language, 2, 1, 7);
        expect(cache, rail, language, 2, 120, 8);
        expect(cache, rail, language, 121, 120, 8);
        expect(cache, rail, language, 122, 120, 9);
        System.out.println("Rail readout interval and invalidation: OK");
    }

    private static void expect(RailReadoutCache<Object, Integer> cache, Object rail, Object language, int tick, int gap, int expected) {
        if (cache.get(rail, language, tick, gap, ignored -> ++reads) != expected || reads != expected) throw new AssertionError();
    }
}
