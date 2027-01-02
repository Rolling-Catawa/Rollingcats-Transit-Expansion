package cn.jstxjf_.rte.render;

import java.lang.ref.WeakReference;
import java.util.function.Function;

final class RailReadoutCache<K, V> {
    private WeakReference<K> rail = new WeakReference<>(null);
    private WeakReference<Object> language = new WeakReference<>(null);
    private int interval;
    private long updated;
    private V value;

    V get(K target, Object locale, long tick, int refresh, Function<K, V> read) {
        if (target != rail.get() || locale != language.get() || interval != refresh || tick < updated || tick - updated >= refresh) {
            value = read.apply(target);
            rail = new WeakReference<>(target);
            language = new WeakReference<>(locale);
            interval = refresh;
            updated = tick;
        }
        return value;
    }
}
