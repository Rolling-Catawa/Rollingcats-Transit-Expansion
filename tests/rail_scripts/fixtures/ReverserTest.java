import cn.jstxjf_.rte.physics.Reverser;

public class ReverserTest {

    public static void main(String[] args) {
        check(Reverser.FORWARD.tractionDirection() == 1 && Reverser.NEUTRAL.tractionDirection() == 0 && Reverser.REVERSE.tractionDirection() == -1, "each position drives forwards, not at all, or backwards");
        check(Reverser.FORWARD.next() == Reverser.NEUTRAL && Reverser.NEUTRAL.next() == Reverser.REVERSE && Reverser.REVERSE.next() == Reverser.FORWARD, "the handle steps forward, neutral, reverse");
        check(Reverser.canChange(0), "the handle can be moved at a standstill");
        check(Reverser.canChange(0.05), "a creeping train counts as standing");
        check(!Reverser.canChange(0.5), "the handle cannot be moved while the train is moving");
        check(Reverser.fromName("reverse") == Reverser.REVERSE && Reverser.fromName("nonsense") == Reverser.FORWARD, "names read back with forward as the fallback");

        check(Reverser.reverseLimit(1000, 0, 1000, 120) == 50, "a reverse move is limited to fifty metres from where it started");
        check(Reverser.reverseLimit(960, 0, 1000, 120) == 10, "a train already reversing keeps what is left of the fifty metres");
        check(Reverser.reverseLimit(130, 0, 135, 120) == 10, "a train cannot reverse past the start of its path");
        check(Reverser.reverseLimit(120, 0, 120, 120) == 0, "a train at the start of its path cannot reverse at all");
        check(Reverser.cappedReverseSpeed(2) == 2 && Reverser.cappedReverseSpeed(20) == Reverser.MAX_REVERSE_SPEED, "reversing is capped at walking pace for a train");
        System.out.println("ReverserTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
