package openhouse.mod.beta;

public class Point {
    int x, y;
    public Point() { }
    public Point(int x, int y) { this.x = x; this.y = y; }
    public int getX() { return x; }
    public int getY() { return y; }
    public void setX(int v) { x = v; }
    public void setY(int v) { y = v; }
    public void setLocation(int nx, int ny) { x = nx; y = ny; }
    public void translate(int dx, int dy) { x += dx; y += dy; }
    public void untranslate(int dx, int dy) { x -= dx; y -= dy; }
    @Override public boolean equals(Object o) { return o instanceof Point && ((Point) o).x == x && ((Point) o).y == y; }
    @Override public int hashCode() { return x * 31 + y; }
    @Override public String toString() { return "Point[" + x + ", " + y + "]"; }
}
