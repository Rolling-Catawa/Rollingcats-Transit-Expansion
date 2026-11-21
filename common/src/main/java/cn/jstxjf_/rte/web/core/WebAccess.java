package cn.jstxjf_.rte.web.core;

import java.net.InetAddress;

public final class WebAccess {

    private WebAccess() {
    }

    public static boolean isAllowed(String remoteAddress, boolean publicAccess) {
        if (remoteAddress == null || remoteAddress.isBlank()) {
            return false;
        }
        if (publicAccess) {
            return true;
        }
        try {
            return InetAddress.getByName(remoteAddress).isLoopbackAddress();
        } catch (Exception e) {
            return false;
        }
    }
}
