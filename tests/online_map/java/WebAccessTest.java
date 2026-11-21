import cn.jstxjf_.rte.web.core.WebAccess;

public class WebAccessTest {

    public static void main(String[] args) {
        check(WebAccess.isAllowed("127.0.0.1", false), "ipv4 loopback allowed when private");
        check(WebAccess.isAllowed("0:0:0:0:0:0:0:1", false), "expanded ipv6 loopback allowed when private");
        check(WebAccess.isAllowed("::1", false), "short ipv6 loopback allowed when private");
        check(!WebAccess.isAllowed("192.168.1.5", false), "lan address rejected when private");
        check(WebAccess.isAllowed("192.168.1.5", true), "lan address allowed when public");
        check(!WebAccess.isAllowed(null, false), "null address rejected");
        check(!WebAccess.isAllowed("", true), "empty address rejected even when public");
        System.out.println("WebAccessTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
