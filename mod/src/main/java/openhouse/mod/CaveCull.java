package openhouse.mod;

import net.minecraft.core.world.pos.TilePos;

public final class CaveCull {
    private CaveCull() { }
    public static final boolean OFF = !openhouse.gate.Speed.on("cavecull");

    public interface Node {
        TilePos openhouse$pos();
        long openhouse$graph();
        boolean openhouse$hasGraph();
        void openhouse$graph(long g);
        int openhouse$seen();
        void openhouse$seen(int epoch);
    }

    static final int[] DX = { 0, 0, 0, 0, -1, 1 }, DY = { -1, 1, 0, 0, 0, 0 }, DZ = { 0, 0, -1, 1, 0, 0 };
    static int opp(int f) { return f ^ 1; }

    public static boolean opened = true, closed, moved = true;
    static final long CLOSED_WAIT_NS = 100_000_000L;
    static long last_walk;
    public static int epoch = 1;
    public static long culled, walks, fills, why_opened, why_closed, why_moved, why_cam;
    static int cam_sx = Integer.MIN_VALUE, cam_sy, cam_sz;
    static Object[] walked_arr;
    static boolean active;

    public static void graph_changed(boolean had, long old, long now) {
        long was = had ? old : -1L;
        if ((now & ~was) != 0) opened = true;
        else if (now != was) closed = true;
    }

    public static final class Scratch {
        final int[] queue = new int[4096];
        final boolean[] open = new boolean[4096], seen = new boolean[4096];
        final TilePos p = new TilePos(0, 0, 0);
    }
    static final Scratch MAIN = new Scratch();

    public static long graph_ns, graph_calls;
    public static long graph(net.minecraft.core.world.WorldSource cache, int x0, int y0, int z0, int sx, int sy, int sz) {
        long t0 = System.nanoTime();
        try { return graph0(cache, x0, y0, z0, sx, sy, sz, MAIN); } finally { graph_ns += System.nanoTime() - t0; graph_calls++; }
    }
    public static long graph(net.minecraft.core.world.WorldSource cache, int x0, int y0, int z0, Scratch sc) {
        return graph0(cache, x0, y0, z0, 16, 16, 16, sc);
    }
    static long graph0(net.minecraft.core.world.WorldSource cache, int x0, int y0, int z0, int sx, int sy, int sz, Scratch sc) {
        if (sx != 16 || sy != 16 || sz != 16) return -1L;
        boolean[] open = sc.open, seen = sc.seen;
        int[] queue = sc.queue;
        TilePos p = sc.p;
        boolean any_open = false, any_closed = false;
        for (int i = 0; i < 4096; i++) {
            p.x = x0 + (i & 15); p.z = z0 + ((i >> 4) & 15); p.y = y0 + (i >> 8);
            boolean o = !cache.isBlockOpaqueCube(p);
            open[i] = o; seen[i] = false;
            if (o) any_open = true; else any_closed = true;
        }
        if (!any_closed) return -1L;
        if (!any_open) return 0L;
        long g = 0;
        for (int s = 0; s < 4096; s++) {
            if (!open[s] || seen[s]) continue;
            int faces = 0, h = 0, t = 0;
            queue[t++] = s; seen[s] = true;
            while (h < t) {
                int i = queue[h++];
                int x = i & 15, z = (i >> 4) & 15, y = i >> 8;
                if (y == 0) faces |= 1; if (y == 15) faces |= 2; if (z == 0) faces |= 4; if (z == 15) faces |= 8; if (x == 0) faces |= 16; if (x == 15) faces |= 32;
                if (x > 0) t = push(i - 1, t, sc); if (x < 15) t = push(i + 1, t, sc);
                if (z > 0) t = push(i - 16, t, sc); if (z < 15) t = push(i + 16, t, sc);
                if (y > 0) t = push(i - 256, t, sc); if (y < 15) t = push(i + 256, t, sc);
            }
            for (int a = 0; a < 6; a++) if ((faces >> a & 1) != 0) for (int b = 0; b < 6; b++) if ((faces >> b & 1) != 0) g |= 1L << (a * 6 + b);
        }
        return g;
    }
    static int push(int j, int t, Scratch sc) {
        if (sc.open[j] && !sc.seen[j]) { sc.seen[j] = true; sc.queue[t++] = j; }
        return t;
    }

    static Node[] grid = new Node[0];
    static byte[] in = new byte[0];
    static int[] q = new int[0];
    static int gx0, gy0, gz0, gw, gh, gd;

    public static long walk_ns, walk_calls;
    public static void walk(Object[] renderers, double cx, double cy, double cz) {
        long t0 = System.nanoTime();
        try { walk0(renderers, cx, cy, cz); } finally { walk_ns += System.nanoTime() - t0; walk_calls++; }
    }
    static void walk0(Object[] renderers, double cx, double cy, double cz) {
        active = false;
        if (OFF || renderers == null || renderers.length == 0) return;
        int sx = floor16(cx), sy = floor16(cy), sz = floor16(cz);
        long now = System.nanoTime();
        boolean same_spot = renderers == walked_arr && sx == cam_sx && sy == cam_sy && sz == cam_sz;
        if (same_spot && !moved && !opened && !(closed && now - last_walk > CLOSED_WAIT_NS)) { active = true; return; }
        if (!same_spot) why_cam++; else if (moved) why_moved++; else if (opened) why_opened++; else why_closed++;
        if (renderers != walked_arr || moved) { fills++; if (!fill_grid(renderers)) return; }
        opened = closed = moved = false;
        last_walk = now;
        walked_arr = renderers;
        bfs(sx, sy, sz);
    }

    static boolean fill_grid(Object[] renderers) {

        int minx = Integer.MAX_VALUE, miny = Integer.MAX_VALUE, minz = Integer.MAX_VALUE, maxx = Integer.MIN_VALUE, maxy = Integer.MIN_VALUE, maxz = Integer.MIN_VALUE;
        for (Object o : renderers) {
            TilePos t = ((Node) o).openhouse$pos();
            int a = t.x >> 4, b = t.y >> 4, c = t.z >> 4;
            if (a < minx) minx = a; if (a > maxx) maxx = a; if (b < miny) miny = b; if (b > maxy) maxy = b; if (c < minz) minz = c; if (c > maxz) maxz = c;
        }
        gx0 = minx; gy0 = miny; gz0 = minz; gw = maxx - minx + 1; gh = maxy - miny + 1; gd = maxz - minz + 1;
        int n = gw * gh * gd;
        if (n > 4_000_000 || n <= 0) { walked_arr = null; return false; }
        if (grid.length < n) { grid = new Node[n]; in = new byte[n]; q = new int[n]; }
        java.util.Arrays.fill(grid, 0, n, null);
        for (Object o : renderers) {
            Node nd = (Node) o;
            TilePos t = nd.openhouse$pos();
            grid[idx((t.x >> 4) - gx0, (t.y >> 4) - gy0, (t.z >> 4) - gz0)] = nd;
        }
        return true;
    }

    static void bfs(int sx, int sy, int sz) {
        java.util.Arrays.fill(in, 0, gw * gh * gd, (byte) 0);

        int csx = sx - gx0, csy = sy - gy0, csz = sz - gz0;
        if (csx < 0 || csz < 0 || csx >= gw || csz >= gd) return;
        if (csy >= gh) csy = gh - 1;
        if (csy < 0) return;
        int start = idx(csx, csy, csz);
        if (grid[start] == null) return;
        if (++epoch == 0) epoch = 1;
        int h = 0, t = 0;
        q[t++] = start; in[start] = (byte) 0x3F; grid[start].openhouse$seen(epoch);
        while (h < t) {
            int i = q[h++];
            Node nd = grid[i];
            int x = i % gw, z = (i / gw) % gd, y = i / (gw * gd);
            int dx = x - csx, dy = y - csy, dz = z - csz;
            long g = nd.openhouse$hasGraph() ? nd.openhouse$graph() : -1L;
            int inc = in[i];
            for (int f = 0; f < 6; f++) {

                if ((DX[f] < 0 && dx > 0) || (DX[f] > 0 && dx < 0) || (DY[f] < 0 && dy > 0) || (DY[f] > 0 && dy < 0) || (DZ[f] < 0 && dz > 0) || (DZ[f] > 0 && dz < 0)) continue;
                if (i != start && !reaches(g, inc, f)) continue;
                int nx = x + DX[f], ny = y + DY[f], nz = z + DZ[f];
                if (nx < 0 || ny < 0 || nz < 0 || nx >= gw || ny >= gh || nz >= gd) continue;
                int j = idx(nx, ny, nz);
                Node m = grid[j];
                if (m == null) continue;
                if (m.openhouse$seen() != epoch) { m.openhouse$seen(epoch); q[t++] = j; }
                in[j] |= (byte) (1 << opp(f));
            }
        }
        walks++;
        cam_sx = sx; cam_sy = sy; cam_sz = sz;
        active = true;
    }

    static boolean reaches(long g, int inc, int f) {
        for (int a = 0; a < 6; a++) if ((inc >> a & 1) != 0 && (g >> (a * 6 + f) & 1) != 0) return true;
        return false;
    }

    static int idx(int x, int y, int z) { return (y * gd + z) * gw + x; }
    static int floor16(double v) { return (int) Math.floor(v) >> 4; }

    public static boolean hidden(Node n) {
        if (!active) return false;
        if (n.openhouse$seen() == epoch) return false;
        culled++;
        return true;
    }
}
