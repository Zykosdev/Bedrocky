package dev.bedrockui.menu;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Sharp text for the Bedrock style screens: whole screen pixels per font pixel, and text that never leaves its box. */
final class ZText {
    private ZText() {}

    private static double cachedScale = 2; private static long cachedAt; private static int cachedWinH = 1080;

    static double guiScale() {
        long now = System.currentTimeMillis();
        if (now - cachedAt > 500) {
            cachedAt = now;
            try {
                Minecraft mc = Minecraft.getInstance();
                Object win = mc.getClass().getMethod("getWindow").invoke(mc);
                Object s = win.getClass().getMethod("getGuiScale").invoke(win);
                if (s instanceof Number n && n.doubleValue() > 0) cachedScale = n.doubleValue();
                Object wh = win.getClass().getMethod("getHeight").invoke(win);
                if (wh instanceof Number n2 && n2.intValue() > 0) cachedWinH = n2.intValue();
            } catch (Throwable ignored) {}
        }
        return cachedScale;
    }

    /** Bedrock's button edges (measured on its Play button): each band is 1/30 of the button's height, in real screen pixels. */
    static int edgePx(float hUnits) {
        int t = Math.round((float) (hUnits * guiScale() / 24f));
        int cap = Math.max(1, Math.round(cachedWinH / 200f));   // big boxes keep a button's band (5 px at 1080p), not a thicker one
        return Math.max(1, Math.min(t, cap));
    }

    /** Bedrock's button bevel inside the box: a light band on the top and left, a dark band on the bottom and right. */
    static void bevel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int light, int dark) {
        double gs = guiScale();
        int t = edgePx(y1 - y0);
        int px0 = (int) Math.round(x0 * gs), py0 = (int) Math.round(y0 * gs), px1 = (int) Math.round(x1 * gs), py1 = (int) Math.round(y1 * gs);
        g.pose().pushMatrix();
        g.pose().scale((float) (1 / gs), (float) (1 / gs));
        g.fill(px0, py0, px1, py0 + t, light);
        g.fill(px0, py0, px0 + t, py1, light);
        g.fill(px0, py1 - t, px1, py1, dark);
        g.fill(px1 - t, py0, px1, py1, dark);
        g.pose().popMatrix();
    }

    /** The band thickness in GUI units (for centring text above the dark band). */
    static float bevelUnits(float hUnits) { return (float) (edgePx(hUnits) / guiScale()); }

    /** The dark outline just outside a button, in real pixels (thin like Bedrock's, not a whole GUI unit). */
    static void outline(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int col) {
        double gs = guiScale();
        int t = edgePx(y1 - y0);
        int px0 = (int) Math.round(x0 * gs), py0 = (int) Math.round(y0 * gs), px1 = (int) Math.round(x1 * gs), py1 = (int) Math.round(y1 * gs);
        g.pose().pushMatrix();
        g.pose().scale((float) (1 / gs), (float) (1 / gs));
        g.fill(px0 - t, py0 - t, px1 + t, py0, col);
        g.fill(px0 - t, py1, px1 + t, py1 + t, col);
        g.fill(px0 - t, py0, px0, py1, col);
        g.fill(px1, py0, px1 + t, py1, col);
        g.pose().popMatrix();
    }

    /** The light line down a button's left side, as thin as its outline. */
    static void leftLine(GuiGraphicsExtractor g, int x0, int y0, int y1, float hUnits, int col) {
        double gs = guiScale();
        int t = edgePx(hUnits);
        g.pose().pushMatrix();
        g.pose().scale((float) (1 / gs), (float) (1 / gs));
        g.fill((int) Math.round(x0 * gs), (int) Math.round(y0 * gs), (int) Math.round(x0 * gs) + t, (int) Math.round(y1 * gs), col);
        g.pose().popMatrix();
    }

    /** The light line along a button's top, as thin as its outline. */
    static void topLine(GuiGraphicsExtractor g, int x0, int y0, int x1, float hUnits, int col) {
        double gs = guiScale();
        int t = edgePx(hUnits);
        g.pose().pushMatrix();
        g.pose().scale((float) (1 / gs), (float) (1 / gs));
        g.fill((int) Math.round(x0 * gs), (int) Math.round(y0 * gs), (int) Math.round(x1 * gs), (int) Math.round(y0 * gs) + t, col);
        g.pose().popMatrix();
    }

    /** Nearest scale that maps each font pixel to a whole number of screen pixels. */
    static float crisp(float sc) {
        double gs = guiScale();
        long px = Math.max(1, Math.round(sc * gs));
        return (float) (px / gs);
    }

    /** Largest crisp scale that is not bigger than sc. */
    static float crispDown(float sc) {
        double gs = guiScale();
        long px = Math.max(1, (long) Math.floor(sc * gs + 1e-4));
        return (float) (px / gs);
    }

    static float snap(float v) { double gs = guiScale(); return (float) (Math.round(v * gs) / gs); }

    static void draw(GuiGraphicsExtractor g, Font f, String s, float x, float cy, float sc, int col, boolean center, boolean bold) {
        sc = crisp(sc);
        float w = f.width(s) * sc;
        float px = snap(center ? x - w / 2f : x), py = snap(cy - 4 * sc);
        g.pose().pushMatrix();
        g.pose().translate(px, py);
        g.pose().scale(sc, sc);
        g.text(f, s, 0, 0, col, false);
        g.pose().popMatrix();
        if (bold) {
            // thicken by one screen pixel only, so letters don't melt into each other
            g.pose().pushMatrix();
            g.pose().translate(px + (float) (1 / guiScale()), py);
            g.pose().scale(sc, sc);
            g.text(f, s, 0, 0, col, false);
            g.pose().popMatrix();
        }
    }

    /** One line that shrinks (a little) and then gets "…" so it stays inside maxW. */
    static void fit(GuiGraphicsExtractor g, Font f, String s, float x, float cy, float maxW, float sc, int col, boolean center, boolean bold) {
        sc = crisp(sc);
        float w = f.width(s) * sc;
        if (w > maxW) {
            float min = crispDown(sc * 0.75f);
            float s2 = crispDown(sc * maxW / w);
            sc = Math.max(min, s2);
            if (f.width(s) * sc > maxW) s = ellipsize(f, s, maxW / sc);
        }
        draw(g, f, s, x, cy, sc, col, center, bold);
    }

    static String ellipsize(Font f, String s, float maxFontPx) {
        if (f.width(s) <= maxFontPx) return s;
        String e = "…";
        while (s.length() > 1 && f.width(s + e) > maxFontPx) s = s.substring(0, s.length() - 1);
        return s.trim() + e;
    }

    static List<String> wrap(Font f, String s, float maxW, float sc) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            String t = line.length() == 0 ? word : line + " " + word;
            if (f.width(t) * sc > maxW && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(word); }
            else line = new StringBuilder(t);
        }
        if (line.length() > 0) out.add(line.toString());
        // a single word longer than the box is cut with an ellipsis
        for (int i = 0; i < out.size(); i++) if (f.width(out.get(i)) * sc > maxW) out.set(i, ellipsize(f, out.get(i), maxW / sc));
        return out;
    }

    /** Centred label inside a box: one line, or two lines (like Bedrock), or a smaller font, never outside the box. */
    static void boxLabel(GuiGraphicsExtractor g, Font f, String s, float cx, float cy, float maxW, float maxH, float sc, int col) {
        if (s.isEmpty()) return;
        sc = crisp(sc);
        if (f.width(s) * sc <= maxW) { draw(g, f, s, cx, cy, sc, col, true, false); return; }
        for (float k = sc; k >= crispDown(sc * 0.7f) - 1e-4; k = crispDown(k - 0.01f)) {
            List<String> lines = wrap(f, s, maxW, k);
            float lh = 10 * k;
            if (lines.size() <= 2 && lines.size() * lh <= maxH + 1) {
                float y = cy - (lines.size() - 1) * lh / 2f;
                for (String l : lines) { draw(g, f, l, cx, y, k, col, true, false); y += lh; }
                return;
            }
            if (k <= 1f / (float) guiScale() + 1e-4) break;
        }
        fit(g, f, s, cx, cy, maxW, sc, col, true, false);
    }
}
