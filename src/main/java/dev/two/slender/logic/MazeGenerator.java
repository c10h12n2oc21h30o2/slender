package dev.two.slender.logic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Random;

public final class MazeGenerator {
    private static final int[][] DIRS = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private MazeGenerator() {
    }

    public static boolean[][] generate(int width, int depth, double braid, Random rnd) {
        boolean[][] open = new boolean[2 * width + 1][2 * depth + 1];
        boolean[][] oks = new boolean[width][depth];
        ArrayDeque arrayDeque = new ArrayDeque<>();
        arrayDeque.push(new int[]{0, 0});
        oks[0][0] = true;
        open[1][1] = true;

        while(!arrayDeque.isEmpty()) {
            int[] peek = (int[])arrayDeque.peek();
            ArrayList<int[]> out = new ArrayList<>();
            for (int[] c : DIRS) {
                int n = peek[0] + c[0];
                int n2 = peek[1] + c[1];
                if (n >= 0 && n2 >= 0 && n < width && n2 < depth && !oks[n][n2]) {
                    out.add(new int[]{n, n2});
                }
            }

            if (out.isEmpty()) {
                arrayDeque.pop();
            } else {
                int[] a = out.get(rnd.nextInt(out.size()));
                oks[a[0]][a[1]] = true;
                open[peek[0] + a[0] + 1][peek[1] + a[1] + 1] = true;
                open[2 * a[0] + 1][2 * a[1] + 1] = true;
                arrayDeque.push(a);
            }
        }

        if (braid > 0.0) {
            braid(open, width, depth, braid, rnd);
        }

        return open;
    }

    private static void braid(boolean[][] open, int width, int depth, double braid, Random rnd) {
        for(int i = 0; i < width; ++i) {
            for(int j = 0; j < depth; ++j) {
                int n = 2 * i + 1;
                int n2 = 2 * j + 1;
                int n3 = 0;
                ArrayList<int[]> out = new ArrayList<>();
                for (int[] c : DIRS) {
                    int n4 = n + c[0];
                    int n5 = n2 + c[1];
                    int n6 = i + c[0];
                    int n7 = j + c[1];
                    if (open[n4][n5]) {
                        ++n3;
                    } else if (n6 >= 0 && n7 >= 0 && n6 < width && n7 < depth) {
                        out.add(new int[]{n4, n5});
                    }
                }

                if (n3 == 1 && !out.isEmpty() && rnd.nextDouble() < braid) {
                    int[] a = out.get(rnd.nextInt(out.size()));
                    open[a[0]][a[1]] = true;
                }
            }
        }

    }

    public static void carve(boolean[][] open, int width, int depth, int x, int z) {
        int n = Math.max(1, Math.min(width, x));
        int n2 = Math.min(open.length - 2, Math.max(width, x));
        int n3 = Math.max(1, Math.min(depth, z));
        int n4 = Math.min(open[0].length - 2, Math.max(depth, z));

        for(int i = n; i <= n2; ++i) {
            for(int j = n3; j <= n4; ++j) {
                open[i][j] = true;
            }
        }

    }

    public static int openCount(boolean[][] open) {
        int n = 0;
        boolean[][] oks = open;
        int length = open.length;

        for(int i = 0; i < length; ++i) {
            boolean[] c = oks[i];
            boolean[] a = c;
            int length2 = c.length;

            for(int j = 0; j < length2; ++j) {
                boolean ok = a[j];
                if (ok) {
                    ++n;
                }
            }
        }

        return n;
    }

    public static boolean isConnected(boolean[][] open) {
        int openCount = openCount(open);
        if (openCount == 0) {
            return true;
        } else {
            int n = -1;
            int n2 = -1;

            label60:
            for(int i = 0; i < open.length; ++i) {
                for(int j = 0; j < open[0].length; ++j) {
                    if (open[i][j]) {
                        n = i;
                        n2 = j;
                        break label60;
                    }
                }
            }

            boolean[][] oks = new boolean[open.length][open[0].length];
            ArrayDeque<int[]> arrayDeque = new ArrayDeque<>();
            arrayDeque.add(new int[]{n, n2});
            oks[n][n2] = true;
            int n3 = 0;

            while(!arrayDeque.isEmpty()) {
                int[] poll = arrayDeque.poll();
                ++n3;
                int[][] dirs = DIRS;
                int length = dirs.length;

                for(int i = 0; i < length; ++i) {
                    int[] c = dirs[i];
                    int n4 = poll[0] + c[0];
                    int n5 = poll[1] + c[1];
                    if (n4 >= 0 && n5 >= 0 && n4 < open.length && n5 < open[0].length && open[n4][n5] && !oks[n4][n5]) {
                        oks[n4][n5] = true;
                        arrayDeque.add(new int[]{n4, n5});
                    }
                }
            }

            return n3 == openCount;
        }
    }
}
