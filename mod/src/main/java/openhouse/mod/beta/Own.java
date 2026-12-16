package openhouse.mod.beta;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public final class Own<K, V> {
    private static final class Key extends WeakReference<Object> {
        final int h;
        Key(Object o, ReferenceQueue<Object> q) { super(o, q); h = System.identityHashCode(o); }
        @Override public int hashCode() { return h; }
        @Override public boolean equals(Object o) { return this == o || o instanceof Key && ((Key) o).h == h && get() != null && ((Key) o).get() == get(); }
    }
    private final ConcurrentHashMap<Key, V> m = new ConcurrentHashMap<>();
    private final ReferenceQueue<Object> q = new ReferenceQueue<>();

    public V get(K k) { return m.isEmpty() ? null : m.get(new Key(k, null)); }
    public void put(K k, V v) {
        for (Reference<?> r; (r = q.poll()) != null; ) m.remove(r);
        m.put(new Key(k, q), v);
    }
    public V get(K k, Function<K, V> make) { V v = get(k); if (v == null) put(k, v = make.apply(k)); return v; }
}
