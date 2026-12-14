package openhouse.mod;

import java.util.ArrayList;
import java.util.AbstractList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.RandomAccess;
import java.util.function.Predicate;
import net.minecraft.core.world.World;

public final class SplitList<E> extends AbstractList<E> implements RandomAccess {
    final World w;
    final List<E> real;
    volatile List<E> snap = new ArrayList<>();

    public SplitList(World w, List<E> real) { this.w = w; this.real = real; }

    public void publish() { snap = new ArrayList<>(real); }

    boolean apart() { return WorldThread.apart(w); }
    List<E> r() { return apart() ? snap : real; }

    @Override public E get(int i) { return r().get(i); }
    @Override public int size() { return r().size(); }
    @Override public boolean isEmpty() { return r().isEmpty(); }
    @Override public boolean contains(Object o) { return r().contains(o); }
    @Override public int indexOf(Object o) { return r().indexOf(o); }
    @Override public int lastIndexOf(Object o) { return r().lastIndexOf(o); }
    @Override public Object[] toArray() { return r().toArray(); }
    @Override public <T> T[] toArray(T[] a) { return r().toArray(a); }
    @Override public Iterator<E> iterator() { return r().iterator(); }
    @Override public ListIterator<E> listIterator() { return r().listIterator(); }
    @Override public ListIterator<E> listIterator(int i) { return r().listIterator(i); }
    @Override public List<E> subList(int a, int b) { return r().subList(a, b); }
    @Override public boolean containsAll(Collection<?> c) { return r().containsAll(c); }

    @Override public boolean add(E e) { if (apart()) { WorldThread.later(() -> real.add(e)); return true; } return real.add(e); }
    @Override public void add(int i, E e) { if (apart()) { WorldThread.later(() -> real.add(Math.min(i, real.size()), e)); return; } real.add(i, e); }
    @Override public E set(int i, E e) { if (apart()) { E old = snap.get(i); WorldThread.later(() -> { int k = real.indexOf(old); if (k >= 0) real.set(k, e); }); return old; } return real.set(i, e); }
    @Override public E remove(int i) { if (apart()) { E old = snap.get(i); WorldThread.later(() -> real.remove(old)); return old; } return real.remove(i); }
    @Override public boolean remove(Object o) { if (apart()) { WorldThread.later(() -> real.remove(o)); return snap.contains(o); } return real.remove(o); }
    @Override public boolean addAll(Collection<? extends E> c) { if (apart()) { List<E> cp = new ArrayList<>(c); WorldThread.later(() -> real.addAll(cp)); return !cp.isEmpty(); } return real.addAll(c); }
    @Override public boolean addAll(int i, Collection<? extends E> c) { if (apart()) { List<E> cp = new ArrayList<>(c); WorldThread.later(() -> real.addAll(Math.min(i, real.size()), cp)); return !cp.isEmpty(); } return real.addAll(i, c); }
    @Override public boolean removeAll(Collection<?> c) { if (apart()) { List<Object> cp = new ArrayList<>(c); WorldThread.later(() -> real.removeAll(cp)); return true; } return real.removeAll(c); }
    @Override public boolean retainAll(Collection<?> c) { if (apart()) { List<Object> cp = new ArrayList<>(c); WorldThread.later(() -> real.retainAll(cp)); return true; } return real.retainAll(c); }
    @Override public boolean removeIf(Predicate<? super E> p) { if (apart()) { WorldThread.later(() -> real.removeIf(p)); return true; } return real.removeIf(p); }
    @Override public void clear() { if (apart()) { WorldThread.later(real::clear); return; } real.clear(); }
}
