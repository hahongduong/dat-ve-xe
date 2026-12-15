package vn.datvexe.ridepool.matching;

import java.util.Arrays;

/**
 * Thuat toan Hungarian (Kuhn-Munkres, ban dung the vi - potentials) O(n^2 * m):
 * phan cong moi hang (khach) cho toi da 1 cot (xe) sao cho TONG chi phi nho nhat.
 * So voi greedy (chon cap re nhat truoc): greedy co the "cuop" xe tot cua khach khac -> tong te hon.
 * Chi phi >= INF nghia la khong ghep duoc.
 */
public final class Hungarian {
    public static final double INF = 1e9;

    private Hungarian() {}

    /** @return assignment[row] = cot duoc gan, hoac -1. */
    public static int[] solve(double[][] cost) {
        int rows = cost.length;
        if (rows == 0) return new int[0];
        int cols = cost[0].length;
        if (rows > cols) { // chuyen vi de dam bao n <= m
            double[][] t = new double[cols][rows];
            for (int i = 0; i < rows; i++) for (int j = 0; j < cols; j++) t[j][i] = cost[i][j];
            int[] colToRow = solve(t);
            int[] res = new int[rows];
            Arrays.fill(res, -1);
            for (int j = 0; j < cols; j++) if (colToRow[j] >= 0) res[colToRow[j]] = j;
            return res;
        }
        int n = rows, m = cols;
        double[] u = new double[n + 1], v = new double[m + 1];
        int[] p = new int[m + 1], way = new int[m + 1];
        for (int i = 1; i <= n; i++) {
            p[0] = i;
            int j0 = 0;
            double[] minv = new double[m + 1];
            Arrays.fill(minv, Double.MAX_VALUE);
            boolean[] used = new boolean[m + 1];
            do {
                used[j0] = true;
                int i0 = p[j0], j1 = 0;
                double delta = Double.MAX_VALUE;
                for (int j = 1; j <= m; j++) {
                    if (used[j]) continue;
                    double cur = cost[i0 - 1][j - 1] - u[i0] - v[j];
                    if (cur < minv[j]) { minv[j] = cur; way[j] = j0; }
                    if (minv[j] < delta) { delta = minv[j]; j1 = j; }
                }
                for (int j = 0; j <= m; j++) {
                    if (used[j]) { u[p[j]] += delta; v[j] -= delta; } else minv[j] -= delta;
                }
                j0 = j1;
            } while (p[j0] != 0);
            do { int j1 = way[j0]; p[j0] = p[j1]; j0 = j1; } while (j0 != 0);
        }
        int[] res = new int[n];
        Arrays.fill(res, -1);
        for (int j = 1; j <= m; j++) {
            if (p[j] != 0 && cost[p[j] - 1][j - 1] < INF) res[p[j] - 1] = j - 1;
        }
        return res;
    }
}
