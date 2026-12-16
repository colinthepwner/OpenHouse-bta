package openhouse.mod.beta;

public class Rectangle {
    int x, y, w, h;
    public Rectangle() { }
    public Rectangle(int x, int y, int w, int h) { setBounds(x, y, w, h); }
    public Rectangle(Point p, Dimension d) { this(p.x, p.y, d.w, d.h); }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getWidth() { return w; }
    public int getHeight() { return h; }
    public void setX(int v) { x = v; }
    public void setY(int v) { y = v; }
    public void setWidth(int v) { w = v; }
    public void setHeight(int v) { h = v; }
    public void setLocation(int nx, int ny) { x = nx; y = ny; }
    public void setSize(int nw, int nh) { w = nw; h = nh; }
    public void setBounds(int nx, int ny, int nw, int nh) { x = nx; y = ny; w = nw; h = nh; }
    public void translate(int dx, int dy) { x += dx; y += dy; }
    public void grow(int dx, int dy) { setBounds(x - dx, y - dy, w + dx * 2, h + dy * 2); }
    public boolean isEmpty() { return w <= 0 || h <= 0; }
    public boolean contains(int px, int py) { return px >= x && py >= y && px < x + w && py < y + h; }
    public boolean contains(Point p) { return contains(p.x, p.y); }
    public boolean intersects(Rectangle r) { return !isEmpty() && !r.isEmpty() && r.x < x + w && r.y < y + h && r.x + r.w > x && r.y + r.h > y; }
    @Override public boolean equals(Object o) { return o instanceof Rectangle && ((Rectangle) o).x == x && ((Rectangle) o).y == y && ((Rectangle) o).w == w && ((Rectangle) o).h == h; }
    @Override public int hashCode() { return ((x * 31 + y) * 31 + w) * 31 + h; }
    @Override public String toString() { return "Rectangle[" + x + ", " + y + ", " + w + ", " + h + "]"; }
}
