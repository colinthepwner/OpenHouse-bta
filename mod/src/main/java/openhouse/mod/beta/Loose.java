package openhouse.mod.beta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class Loose<T> extends ArrayList<T> {
    private final T[] a;
    private Loose(T[] a) { super(Arrays.asList(a)); this.a = a; }
    public static List<Object> list(Object[] a) { return new Loose<>(a); }

    @Override public T set(int i, T v) { if (size() == a.length) a[i] = v; return super.set(i, v); }

    @Override public Object[] toArray() { Object[] r = Arrays.copyOf(a, size()); for (int i = 0; i < r.length; i++) r[i] = get(i); return r; }
    @Override public void sort(Comparator<? super T> c) { super.sort(c); if (size() == a.length) for (int i = 0; i < a.length; i++) a[i] = get(i); }
}
