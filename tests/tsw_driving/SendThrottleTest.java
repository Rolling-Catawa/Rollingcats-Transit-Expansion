import cn.jstxjf_.rte.physics.SendThrottle;

public final class SendThrottleTest {

    private static int failures;

    public static void main(String[] args) {
        final SendThrottle throttle = new SendThrottle();
        checkTrue("first value sent", throttle.offer(10, 0));
        checkTrue("same value skipped", !throttle.offer(10, 50));
        checkTrue("too soon held back", !throttle.offer(12, 50));
        checkTrue("flush before interval", throttle.flush(80) == null);
        checkTrue("flush after interval", Integer.valueOf(12).equals(throttle.flush(100)));
        checkTrue("nothing pending", throttle.flush(200) == null);
        checkTrue("later value sent", throttle.offer(15, 300));
        checkTrue("pending replaced by same as sent", !throttle.offer(16, 320) && !throttle.offer(15, 330) && throttle.flush(500) == null);
        final SendThrottle forced = new SendThrottle();
        forced.offer(5, 0);
        forced.offer(10, 20);
        checkTrue("force sends held back value", Integer.valueOf(10).equals(forced.force(10)));
        checkTrue("force skips value already sent", forced.force(10) == null);
        checkTrue("nothing pending after force", forced.flush(1000) == null);
        if (failures > 0) {
            System.out.println("SendThrottleTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("SendThrottleTest OK");
    }

    private static void checkTrue(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
