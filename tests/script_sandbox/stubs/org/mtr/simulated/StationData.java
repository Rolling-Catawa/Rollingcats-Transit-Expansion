package org.mtr.simulated;

import java.lang.reflect.Proxy;
import java.util.LinkedHashSet;
import java.util.Set;

public final class StationData {

    @SuppressWarnings("unchecked")
    public static Set<String> connectingStations() {
        final Set<String> backing = new LinkedHashSet<>();
        backing.add("a");
        backing.add("b");
        return (Set<String>) Proxy.newProxyInstance(StationData.class.getClassLoader(), new Class<?>[]{Set.class},
            (self, method, args) -> method.invoke(backing, args));
    }
}
