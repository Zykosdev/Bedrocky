package dev.bedrockui.menu;

import java.nio.charset.StandardCharsets;

/** Small QR Code encoder (byte mode, error correction M, versions 1-10), enough for a profile link. */
final class ZQr {
    private ZQr() {}

    // error correction M: codewords per block and block counts, versions 1..10
    private static final int[] ECC_PER_BLOCK = { 10, 16, 26, 18, 24, 16, 18, 22, 22, 26 };
    private static final int[] NUM_BLOCKS = { 1, 1, 1, 2, 2, 4, 4, 4, 5, 5 };

    /** Returns a square module matrix (true = dark), or null if the text is too long. */
    static boolean[][] encode(String text) {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        for (int ver = 1; ver <= 10; ver++) {
            int cap = dataCodewords(ver);
            int ccBits = ver <= 9 ? 8 : 16;
            int bits = 4 + ccBits + data.length * 8;
            if (bits > cap * 8) continue;
            BitBuf bb = new BitBuf();
            bb.put(4, 4);
            bb.put(data.length, ccBits);
            for (byte b : data) bb.put(b & 0xFF, 8);
            bb.put(0, Math.min(4, cap * 8 - bb.len));
            bb.put(0, (8 - bb.len % 8) % 8);
            for (int pad = 0xEC; bb.len < cap * 8; pad ^= 0xEC ^ 0x11) bb.put(pad, 8);
            byte[] cw = interleave(ver, bb.bytes(cap));
            return build(ver, cw);
        }
        return null;
    }

    private static int rawModules(int ver) {
        int r = (16 * ver + 128) * ver + 64;
        if (ver >= 2) { int na = ver / 7 + 2; r -= (25 * na - 10) * na - 55; if (ver >= 7) r -= 36; }
        return r;
    }

    private static int dataCodewords(int ver) { return rawModules(ver) / 8 - ECC_PER_BLOCK[ver - 1] * NUM_BLOCKS[ver - 1]; }

    private static byte[] interleave(int ver, byte[] data) {
        int nb = NUM_BLOCKS[ver - 1], ecl = ECC_PER_BLOCK[ver - 1], raw = rawModules(ver) / 8;
        int nShort = nb - raw % nb, shortLen = raw / nb;
        byte[][] blocks = new byte[nb][];
        byte[] div = divisor(ecl);
        for (int i = 0, k = 0; i < nb; i++) {
            int dl = shortLen - ecl + (i < nShort ? 0 : 1);
            byte[] dat = new byte[dl];
            System.arraycopy(data, k, dat, 0, dl);
            k += dl;
            byte[] ecc = remainder(dat, div);
            byte[] blk = new byte[shortLen + 1];
            System.arraycopy(dat, 0, blk, 0, dl);
            System.arraycopy(ecc, 0, blk, blk.length - ecl, ecl);
            blocks[i] = blk;
            blocks[i][dl] = i < nShort ? 0 : blocks[i][dl];
            if (i < nShort) { // shift ecc so a short block keeps a hole at position dl
                byte[] b2 = new byte[shortLen + 1];
                System.arraycopy(dat, 0, b2, 0, dl);
                System.arraycopy(ecc, 0, b2, dl + 1, ecl);
                blocks[i] = b2;
            }
        }
        byte[] out = new byte[raw];
        int o = 0;
        for (int i = 0; i < shortLen + 1; i++)
            for (int j = 0; j < nb; j++)
                if (i != shortLen - ecl || j >= nShort) out[o++] = blocks[j][i];
        return out;
    }

    private static int mul(int x, int y) {
        int z = 0;
        for (int i = 7; i >= 0; i--) { z = (z << 1) ^ ((z >>> 7) * 0x11D); z ^= ((y >>> i) & 1) * x; }
        return z & 0xFF;
    }

    private static byte[] divisor(int degree) {
        byte[] r = new byte[degree];
        r[degree - 1] = 1;
        int root = 1;
        for (int i = 0; i < degree; i++) {
            for (int j = 0; j < r.length; j++) {
                r[j] = (byte) mul(r[j] & 0xFF, root);
                if (j + 1 < r.length) r[j] ^= r[j + 1];
            }
            root = mul(root, 0x02);
        }
        return r;
    }

    private static byte[] remainder(byte[] data, byte[] div) {
        byte[] r = new byte[div.length];
        for (byte b : data) {
            int f = (b ^ r[0]) & 0xFF;
            System.arraycopy(r, 1, r, 0, r.length - 1);
            r[r.length - 1] = 0;
            for (int i = 0; i < r.length; i++) r[i] ^= (byte) mul(div[i] & 0xFF, f);
        }
        return r;
    }

    // ---------- matrix ----------

    private static boolean[][] build(int ver, byte[] cw) {
        int n = ver * 4 + 17;
        boolean[][] best = null;
        int bestPen = Integer.MAX_VALUE;
        for (int mask = 0; mask < 8; mask++) {
            boolean[][] m = new boolean[n][n], f = new boolean[n][n];
            functionPatterns(ver, n, m, f);
            drawCodewords(n, cw, m, f);
            applyMask(n, mask, m, f);
            drawFormat(n, mask, m, f);
            if (ver >= 7) drawVersion(ver, n, m, f);
            int pen = penalty(n, m);
            if (pen < bestPen) { bestPen = pen; best = m; }
        }
        return best;
    }

    private static void set(boolean[][] m, boolean[][] f, int x, int y, boolean dark) { m[y][x] = dark; f[y][x] = true; }

    private static void functionPatterns(int ver, int n, boolean[][] m, boolean[][] f) {
        for (int i = 0; i < n; i++) { set(m, f, 6, i, i % 2 == 0); set(m, f, i, 6, i % 2 == 0); }
        finder(n, m, f, 3, 3); finder(n, m, f, n - 4, 3); finder(n, m, f, 3, n - 4);
        int[] pos = alignPos(ver, n);
        for (int i = 0; i < pos.length; i++)
            for (int j = 0; j < pos.length; j++)
                if (!(i == 0 && j == 0 || i == 0 && j == pos.length - 1 || i == pos.length - 1 && j == 0))
                    for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++)
                        set(m, f, pos[i] + dx, pos[j] + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
        drawFormat(n, 0, m, f); // reserve
        if (ver >= 7) drawVersion(ver, n, m, f);
    }

    private static void finder(int n, boolean[][] m, boolean[][] f, int cx, int cy) {
        for (int dy = -4; dy <= 4; dy++) for (int dx = -4; dx <= 4; dx++) {
            int x = cx + dx, y = cy + dy;
            if (x < 0 || y < 0 || x >= n || y >= n) continue;
            int d = Math.max(Math.abs(dx), Math.abs(dy));
            set(m, f, x, y, d != 2 && d != 4);
        }
    }

    private static int[] alignPos(int ver, int n) {
        if (ver == 1) return new int[0];
        int num = ver / 7 + 2;
        int step = (ver * 8 + num * 3 + 5) / (num * 4 - 4) * 2;
        int[] r = new int[num];
        r[0] = 6;
        for (int i = num - 1, p = n - 7; i >= 1; i--, p -= step) r[i] = p;
        return r;
    }

    private static void drawFormat(int n, int mask, boolean[][] m, boolean[][] f) {
        int data = (0 << 3) | mask; // ecc M = 0b00
        int rem = data;
        for (int i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
        int bits = (data << 10 | rem) ^ 0x5412;
        for (int i = 0; i <= 5; i++) set(m, f, 8, i, ((bits >>> i) & 1) != 0);
        set(m, f, 8, 7, ((bits >>> 6) & 1) != 0);
        set(m, f, 8, 8, ((bits >>> 7) & 1) != 0);
        set(m, f, 7, 8, ((bits >>> 8) & 1) != 0);
        for (int i = 9; i < 15; i++) set(m, f, 14 - i, 8, ((bits >>> i) & 1) != 0);
        for (int i = 0; i < 8; i++) set(m, f, n - 1 - i, 8, ((bits >>> i) & 1) != 0);
        for (int i = 8; i < 15; i++) set(m, f, 8, n - 15 + i, ((bits >>> i) & 1) != 0);
        set(m, f, 8, n - 8, true);
    }

    private static void drawVersion(int ver, int n, boolean[][] m, boolean[][] f) {
        int rem = ver;
        for (int i = 0; i < 12; i++) rem = (rem << 1) ^ ((rem >>> 11) * 0x1F25);
        long bits = (long) ver << 12 | rem;
        for (int i = 0; i < 18; i++) {
            boolean b = ((bits >>> i) & 1) != 0;
            int a = n - 11 + i % 3, c = i / 3;
            set(m, f, a, c, b); set(m, f, c, a, b);
        }
    }

    private static void drawCodewords(int n, byte[] cw, boolean[][] m, boolean[][] f) {
        int i = 0;
        for (int right = n - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int vert = 0; vert < n; vert++)
                for (int j = 0; j < 2; j++) {
                    int x = right - j;
                    boolean up = ((right + 1) & 2) == 0;
                    int y = up ? n - 1 - vert : vert;
                    if (!f[y][x] && i < cw.length * 8) { m[y][x] = ((cw[i >>> 3] >>> (7 - (i & 7))) & 1) != 0; i++; }
                }
        }
    }

    private static void applyMask(int n, int mask, boolean[][] m, boolean[][] f) {
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            boolean inv = switch (mask) {
                case 0 -> (x + y) % 2 == 0;
                case 1 -> y % 2 == 0;
                case 2 -> x % 3 == 0;
                case 3 -> (x + y) % 3 == 0;
                case 4 -> (x / 3 + y / 2) % 2 == 0;
                case 5 -> x * y % 2 + x * y % 3 == 0;
                case 6 -> (x * y % 2 + x * y % 3) % 2 == 0;
                default -> ((x + y) % 2 + x * y % 3) % 2 == 0;
            };
            if (!f[y][x] && inv) m[y][x] = !m[y][x];
        }
    }

    private static int penalty(int n, boolean[][] m) {
        int p = 0, dark = 0;
        for (int y = 0; y < n; y++) {
            int run = 1, runC = 1;
            for (int x = 0; x < n; x++) {
                if (m[y][x]) dark++;
                if (x > 0) {
                    if (m[y][x] == m[y][x - 1]) { run++; if (run == 5) p += 3; else if (run > 5) p++; } else run = 1;
                    if (m[x][y] == m[x - 1][y]) { runC++; if (runC == 5) p += 3; else if (runC > 5) p++; } else runC = 1;
                }
                if (x > 0 && y > 0 && m[y][x] == m[y][x - 1] && m[y][x] == m[y - 1][x] && m[y][x] == m[y - 1][x - 1]) p += 3;
            }
        }
        int k = (Math.abs(dark * 20 - n * n * 10) + n * n - 1) / (n * n) - 1;
        return p + Math.max(0, k) * 10;
    }

    private static final class BitBuf {
        int len; final java.util.BitSet bits = new java.util.BitSet();
        void put(int v, int n) { for (int i = n - 1; i >= 0; i--) bits.set(len++, ((v >>> i) & 1) != 0); }
        byte[] bytes(int count) {
            byte[] r = new byte[count];
            for (int i = 0; i < len && i / 8 < count; i++) if (bits.get(i)) r[i >>> 3] |= (byte) (1 << (7 - (i & 7)));
            return r;
        }
    }
}
