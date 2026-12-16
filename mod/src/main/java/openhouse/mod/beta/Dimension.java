package openhouse.mod.beta;

public class Dimension {
    int w, h;
    public Dimension() { }
    public Dimension(int w, int h) { setSize(w, h); }
    public int getWidth() { return w; }
    public int getHeight() { return h; }
    public void setWidth(int v) { w = v; }
    public void setHeight(int v) { h = v; }
    public void setSize(int nw, int nh) { w = nw; h = nh; }
    @Override public boolean equals(Object o) { return o instanceof Dimension && ((Dimension) o).w == w && ((Dimension) o).h == h; }
    @Override public int hashCode() { return w * 31 + h; }
    @Override public String toString() { return "Dimension[" + w + ", " + h + "]"; }
}
