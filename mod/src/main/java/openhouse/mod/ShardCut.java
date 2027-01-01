package openhouse.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class ShardCut {
    private ShardCut() { }

    static int big = 1;
    static List<int[]> cut(int[] col, int iw, int ih, Random rnd) {
        List<int[]> out = new ArrayList<>();
        int[] owner = new int[iw * ih];
        java.util.Arrays.fill(owner, -1);
        int lx = iw / 2, ly = ih - 1;

        int all = 0;
        for (int c : col) if (c != 0) all++;
        big = Math.max(1, all / 800);
        while (true) {
            int seed = -1, best = Integer.MAX_VALUE;
            for (int y = ih - 1; y >= 0 && seed < 0; y--) {
                for (int x = 0; x < iw; x++) {
                    int i = y * iw + x;
                    if (col[i] == 0 || owner[i] >= 0) continue;
                    int d = Math.abs(x - lx) + Math.abs(y - ly);
                    if (d < best) { best = d; seed = i; }
                }
            }
            if (seed < 0) break;
            int id = out.size(), want = (3 + rnd.nextInt(7)) * big;
            List<Integer> mine = new ArrayList<>(), edge = new ArrayList<>();
            owner[seed] = id; mine.add(seed); edge.add(seed);
            while (mine.size() < want && !edge.isEmpty()) {
                int from = edge.get(rnd.nextInt(edge.size()));
                List<Integer> nb = new ArrayList<>();
                int fx = from % iw, fy = from / iw;
                int[][] d4 = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
                for (int[] d : d4) {
                    int x = fx + d[0], y = fy + d[1];
                    if (x < 0 || y < 0 || x >= iw || y >= ih) continue;
                    int j = y * iw + x;
                    if (col[j] != 0 && owner[j] < 0) nb.add(j);
                }
                if (nb.isEmpty()) { edge.remove((Integer) from); continue; }
                int j = nb.get(rnd.nextInt(nb.size()));
                owner[j] = id; mine.add(j); edge.add(j);
            }
            int[] a = new int[mine.size()];
            for (int q = 0; q < a.length; q++) a[q] = mine.get(q);
            out.add(a);
            lx = seed % iw; ly = seed / iw;
        }
        return out;
    }
}
