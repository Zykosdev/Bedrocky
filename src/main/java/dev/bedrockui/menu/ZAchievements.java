package dev.bedrockui.menu;

import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZAchievements extends Screen {
   private static final Path TRACKED = Path.of("config", "orevista_tracked.txt");
   private static final Path VIEW = Path.of("config", "orevista_achievements_view.txt");
   static final String[] FILTERS = new String[]{"Default Order", "Newest to Oldest", "In Progress", "Not Started", "Completed"};
   private final Screen parent;
   private final String xuid;
   private final ZB b = new ZB();
   private final ZNav nav = new ZNav();
   private boolean grid;
   private boolean picker;
   private int filter;
   private float scroll;
   private float maxScroll;
   private final long playTicks;
   static String pendingToast;
   private String note = "";
   private long noteAt;
   private static final Path UNTRACKED = Path.of("config", "orevista_untracked.txt");

   public ZAchievements(Screen parent, String xuid, long playTicks) {
        super(Component.literal(L.t("Achievements")));
        this.parent = parent;
        this.xuid = xuid;
        this.playTicks = playTicks;
        try { grid = Files.readString(VIEW).trim().equals("grid"); } catch (Throwable ignored) {}
    }

   @Override public boolean isPauseScreen() { return parent == null || parent.isPauseScreen(); }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      ZPlay.clearLwpDirt();

      try {
         if (this.parent != null) {
            this.parent.extractBackground(var1, -1, -1, var4);
            return;
         }
      } catch (Throwable throwable) {
      }

      if (!NoBlur.bg(this, var1, var4)) {
         super.extractBackground(var1, var2, var3, var4);
      }
   }

   private void close() { minecraft.gui.setScreen(parent); }

   @Override public void onClose() { close(); }

   static List<String> tracked() {
        try { return new ArrayList<>(Files.readAllLines(TRACKED)); } catch (Throwable t) { return new ArrayList<>(); }
    }

   static void track(String id) {
        List<String> l = tracked();
        if (!l.contains(id)) l.add(id);
        List<String> u = untracked(); u.remove(id);
        try { Files.createDirectories(TRACKED.getParent()); Files.write(TRACKED, l); Files.write(UNTRACKED, u); } catch (Throwable ignored) {}
    }

   static List<String> untracked() {
        try { return new ArrayList<>(Files.readAllLines(UNTRACKED)); } catch (Throwable t) { return new ArrayList<>(); }
    }

   static void untrack(String id) {
        List<String> t = tracked(); t.remove(id);
        List<String> u = untracked(); if (!u.contains(id)) u.add(id);
        try { Files.createDirectories(TRACKED.getParent()); Files.write(TRACKED, t); Files.write(UNTRACKED, u); } catch (Throwable ignored) {}
    }

   static boolean inProgress(XboxLive.Achievement a) {
        if (a.done) return false;
        if (tracked().contains(a.id)) return true;
        return a.started && !untracked().contains(a.id);
    }

   // ================= drawing =================

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        super.extractRenderState(g, mouseX, mouseY, pt);
        b.begin(width, height, font, picker ? -1 : mouseX, picker ? -1 : mouseY);
        float ts = b.txt();
        XboxLive.ProfileData pd = XboxLive.profile(xuid);

        drawSummary(g, pd, ts);

        // view toggle + filter
        int y0 = b.Y(25), y1 = b.Y(48.5f);
        int vx0 = b.X(124), vx1 = b.X(145.5f), fx0 = b.X(148), fx1 = b.X(169.5f);
        b.elevated(g, vx0, y0, vx1, y1, ZB.DARK, b.over(vx0, y0, vx1, y1));
        int is = b.Y(10), cx = (vx0 + vx1) / 2, cy = Math.round(b.midY(y0, y1));
        // the icon shows the view you switch TO: list lines while in grid, four dots while in list
        if (grid) {
            int t = Math.max(1, is / 9);
            for (int i = 0; i < 3; i++) {
                int ly = cy - is / 3 + i * is / 3;
                g.fill(cx - is / 2, ly, cx - is / 2 + 2 * t, ly + t, 0xFFFFFFFF);
                g.fill(cx - is / 2 + 4 * t, ly, cx + is / 2, ly + t, 0xFFFFFFFF);
            }
        } else {
            int d = Math.max(2, is / 5);
            for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) g.fill(cx - d - d / 2 + i * 2 * d, cy - d - d / 2 + j * 2 * d, cx - d / 2 + i * 2 * d, cy - d / 2 + j * 2 * d, 0xFFFFFFFF);
        }
        b.hit(vx0, y0, vx1, y1, () -> { grid = !grid; scroll = 0; try { Files.writeString(VIEW, grid ? "grid" : "list"); } catch (Throwable ignored) {} });
        b.elevated(g, fx0, y0, fx1, y1, ZB.DARK, b.over(fx0, y0, fx1, y1));
        if (!ZFriends.icon(g, "filter@0.5x.icon", (fx0 + fx1) / 2 - is / 2, cy - is / 2, is, is)) funnel(g, (fx0 + fx1) / 2, cy, is);
        b.hit(fx0, y0, fx1, y1, () -> picker = true);
        if (filter != 0) {   // active filter chip with ✕, like Bedrock
            String chip = L.t(FILTERS[filter]);
            int cx0 = fx1 + b.X(1.5f), cw = Math.round(font.width(chip) * ZText.crisp(ts)) + b.X(20), cy0 = b.Y(30), cy1 = b.Y(43.5f);
            g.fill(cx0, cy0, cx0 + cw, cy1, 0xE0313233);
            ZText.draw(g, font, chip, cx0 + b.X(4), (cy0 + cy1) / 2f + 0.5f, ts, 0xFFFFFFFF, false, false);
            ZFriends.drawCross(g, cx0 + cw - b.X(8), (cy0 + cy1) / 2, b.Y(6));
            b.hit(cx0, cy0, cx0 + cw, cy1, () -> { filter = 0; scroll = 0; });
        }

        // list
        int top = b.Y(52), bottom = height;
        g.enableScissor(b.X(120), top, width, bottom);
        b.clipTop = top; b.clipBottom = bottom;
        float content = drawList(g, pd, b.Y(57.5f) - Math.round(scroll), ts) + Math.round(scroll) - top;
        b.clipTop = -1; b.clipBottom = Integer.MAX_VALUE;
        g.disableScissor();
        maxScroll = Math.max(0, content - (bottom - top) + b.Y(6));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        b.scrollbar(g, b.X(463), b.Y(26), b.X(466.5f), bottom - b.Y(4), scroll, maxScroll, bottom - top, Math.max(content, 1), false);

        b.topBar(g, L.t("ACHIEVEMENTS"), this::close, false);
        if (pendingToast != null) { note = pendingToast; noteAt = System.currentTimeMillis(); pendingToast = null; }
        if (!note.isEmpty() && System.currentTimeMillis() - noteAt < 3000) {
            int w = Math.round(font.width(note) * ZText.crisp(ts)) + b.X(10);
            int nx0 = width / 2 - w / 2, ny0 = b.Y(243), ny1 = b.Y(255);
            g.fill(nx0, ny0, nx0 + w, ny1, 0xF0242526);
            ZText.draw(g, font, note, width / 2f, (ny0 + ny1) / 2f + 0.5f, ts, 0xFFFFFFFF, true, false);
        }
        if (picker) drawPicker(g, mouseX, mouseY);
        else nav.draw(g, b.boxes, Math.max(1, height / 270));
    }

   private void funnel(GuiGraphicsExtractor g, int cx, int cy, int s) {
        for (int i = 0; i < s / 2; i++) g.fill(cx - s / 2 + i, cy - s / 2 + i, cx + s / 2 - i, cy - s / 2 + i + 1, 0xFFFFFFFF);
        g.fill(cx - 1, cy, cx + 1, cy + s / 2, 0xFFFFFFFF);
    }

   private void drawSummary(GuiGraphicsExtractor g, XboxLive.ProfileData pd, float ts) {
        int x0 = b.X(8), x1 = b.X(119.5f);
        g.fill(x0, b.Y(25), x1, b.Y(149), 0xFF1E1E1F);
        g.fill(x0 + b.X(0.7f), b.Y(25.7f), x1 - b.X(0.7f), b.Y(73), 0xFF48494A);
        g.fill(x0 + b.X(0.7f), b.Y(25.7f), x1 - b.X(0.7f), b.Y(26.4f), 0xFF5A5B5C);
        int pct = pd.total == 0 ? 0 : Math.round(pd.earned * 100f / pd.total);
        String book = pct >= 100 ? "100" : pct >= 75 ? "75" : pct >= 50 ? "50" : pct >= 25 ? "25" : "0";
        int bw = b.X(24), bh = b.Y(20);
        if (!ZFriends.icon(g, book + "-Achievement-Book", b.X(30.5f), b.Y(34.5f), bw, bh)) g.fill(b.X(30.5f), b.Y(34.5f), b.X(30.5f) + bw, b.Y(34.5f) + bh, 0xFFC0392B);
        ZText.draw(g, font, pd.loaded ? pct + "%" : "…", b.X(60), b.Y(45), ZText.crisp(2.8f * b.uy()), 0xFFFFFFFF, false, true);
        ZText.draw(g, font, pd.loaded ? pd.earned + L.t(" of ") + pd.total + L.t(" completed") : L.t("Loading…"), (x0 + x1) / 2f, b.Y(64.5f), ts, 0xFFFFFFFF, true, false);
        int tracked = 0;
        for (XboxLive.Achievement a : pd.all) if (inProgress(a)) tracked++;
        stat(g, b.Y(74), "hourglass@0.5x.icon", L.t("In Progress"), String.valueOf(tracked));
        stat(g, b.Y(99), "gamerscore@0.5x.icon", L.t("Gamerscore"), pd.scoreEarned + "/" + pd.scoreTotal);
        long h = playTicks / 20 / 3600;
        stat(g, b.Y(124), "time@0.5x.icon", L.t("Time played"), h + (h == 1 ? L.t(" hour") : L.t(" hours")));
    }

   private void stat(GuiGraphicsExtractor g, int y, String icon, String label, String value) {
        int x0 = b.X(8.7f), x1 = b.X(118.8f), y1 = y + b.Y(24.3f);
        g.fill(x0, y, x1, y1, 0xFF313233);
        g.fill(x0, y1, x1, y1 + b.Y(0.7f), 0xFF1E1E1F);
        int is = b.Y(11);
        if (!ZFriends.icon(g, icon, b.X(13.5f), (y + y1) / 2 - is / 2, is, is)) g.fill(b.X(13.5f), (y + y1) / 2 - is / 2, b.X(13.5f) + is, (y + y1) / 2 + is / 2, 0xFF8B8B8D);
        ZText.draw(g, font, label, b.X(30.5f), y + b.Y(7.5f), b.txt(), 0xFFB1B2B5, false, false);
        ZText.draw(g, font, value, b.X(30.5f), y + b.Y(17.5f), b.txt(), 0xFFFFFFFF, false, true);
    }

   private List<XboxLive.Achievement> filtered(XboxLive.ProfileData pd, int which) {
        List<XboxLive.Achievement> l = new ArrayList<>();
        for (XboxLive.Achievement a : pd.all) {
            boolean ok = switch (which) {
                case 0 -> inProgress(a);
                case 1 -> a.done;
                default -> !a.done && !inProgress(a);
            };
            if (ok) l.add(a);
        }
        if (which == 1) l.sort((x, y) -> Long.compare(y.unlocked, x.unlocked));
        return l;
    }

   /** Returns the bottom y of the content. */
    private int drawList(GuiGraphicsExtractor g, XboxLive.ProfileData pd, int y, float ts) {
        if (!pd.loaded) { ZText.draw(g, font, L.t("Loading achievements…"), b.X(292), y + b.Y(20), ts, 0xFFFFFFFF, true, false); return y + b.Y(40); }
        if (pd.denied) { ZText.draw(g, font, L.t("Couldn't load achievements."), b.X(292), y + b.Y(20), ts, 0xFFFFFFFF, true, false); return y + b.Y(40); }
        String[] names = { L.t("In Progress"), L.t("@plural|Completed"), L.t("Not Started") };
        int[] cols = { 0xFF86A8F5, 0xFF8CDB78, 0xFFB1B2B5 };
        int[] order;
        switch (filter) {
            case 1 -> {   // recent first: everything by unlock time
                List<XboxLive.Achievement> l = new ArrayList<>(pd.all);
                l.sort((a, c) -> Long.compare(c.unlocked, a.unlocked));
                return section(g, y, L.t("Newest to Oldest"), 0xFF86A8F5, l, ts);
            }
            case 2 -> order = new int[] { 0 };
            case 3 -> order = new int[] { 2 };
            case 4 -> order = new int[] { 1 };
            default -> order = new int[] { 0, 1, 2 };
        }
        for (int k : order) {
            List<XboxLive.Achievement> l = filtered(pd, k);
            if (l.isEmpty()) continue;
            y = section(g, y, names[k], cols[k], l, ts) + b.Y(18);
        }
        return y;
    }

   private int section(GuiGraphicsExtractor g, int y, String title, int col, List<XboxLive.Achievement> l, float ts) {
        int x0 = b.X(124.5f), x1 = b.X(459);
        int tw = Math.round(font.width(title) * ZText.crisp(ts)) + b.X(9);
        g.fill(x0, y, x0 + tw, y + b.Y(10), col);
        ZText.draw(g, font, title, x0 + b.X(4), y + b.Y(5) + 0.5f, ts, 0xFF1E1E1F, false, false);
        g.fill(x0, y + b.Y(10), x1, y + b.Y(13), col);
        y += b.Y(14);
        if (!grid) {
            for (XboxLive.Achievement a : l) { row(g, y, a, ts); y += b.Y(35); }
            return y;
        }
        // Bedrock grid: 4 tiles per row, 78.5 wide on an 88 pitch, 77.5 tall (46 picture + name)
        int tw2 = b.X(78.5f), pitch = b.X(88), th = b.Y(77.5f), gap = b.Y(8);
        for (int i = 0; i < l.size(); i++) {
            int tx = x0 + (i % 4) * pitch, ty = y + (i / 4) * (th + gap);
            tile(g, tx, ty, tw2, th, l.get(i), ts);
        }
        return y + ((l.size() + 3) / 4) * (th + gap);
    }

   private void row(GuiGraphicsExtractor g, int y, XboxLive.Achievement a, float ts) {
        int x0 = b.X(124.5f), x1 = b.X(459), y1 = y + b.Y(34);
        if (y1 < b.clipTop || y > b.clipBottom) return;
        boolean hov = b.over(x0, y, x1, y1) && y >= b.clipTop;
        b.elevated(g, x0, y, x1, y1, ZB.DARK, hov);
        art(g, a, b.X(128.8f), y + b.Y(4.3f), b.X(172.5f), y + b.Y(30.3f));
        String sc = String.valueOf(a.score);
        float sw = font.width(sc) * ZText.crisp(ts);
        ZText.fit(g, font, a.name, b.X(176.8f), y + b.Y(10.3f), b.X(425.8f) - b.X(176.8f), ZText.crisp(0.9f * b.uy()), 0xFFFFFFFF, false, false);
        ZText.draw(g, font, ZText.ellipsize(font, a.desc, (b.X(425.8f) - b.X(176.8f)) / ZText.crisp(ts)), b.X(176.8f), y + b.Y(20), ts, 0xFFD0D1D4, false, false);
        if (inProgress(a)) {
            int bx0 = b.X(176.8f), bx1 = b.X(425.8f), by = y + b.Y(27.5f);
            g.fill(bx0, by, bx1, by + Math.max(1, b.Y(0.8f)), 0xFF58585A);
            g.fill(bx0, by - Math.max(1, b.Y(0.4f)), bx0 + Math.round((bx1 - bx0) * a.progress), by + Math.max(2, b.Y(1.2f)), 0xFF86A8F5);
        }
        ZText.draw(g, font, sc, b.X(450.8f) - sw, (y + y1) / 2f, ts, 0xFFD0D1D4, false, false);
        int gs = b.Y(7);
        ZFriends.icon(g, "gamerscore_icon", Math.round(b.X(447.5f) - sw - gs), (y + y1) / 2 - gs / 2, gs, gs);
        b.hit(x0, y, x1, y1, () -> minecraft.gui.setScreen(new Detail(this, a)));
    }

   private void tile(GuiGraphicsExtractor g, int x0, int y0, int w, int h, XboxLive.Achievement a, float ts) {
        if (y0 + h < b.clipTop || y0 > b.clipBottom) return;
        boolean hov = b.over(x0, y0, x0 + w, y0 + h) && y0 >= b.clipTop;
        g.fill(x0, y0, x0 + w, y0 + h, hov ? 0xFFFFFFFF : 0xFF1E1E1F);
        int ih = b.Y(46.5f);
        g.fill(x0 + b.X(0.7f), y0 + b.Y(0.7f), x0 + w - b.X(0.7f), y0 + ih, 0xFF313233);
        art(g, a, x0 + b.X(0.7f), y0 + b.Y(0.7f), x0 + w - b.X(0.7f), y0 + ih);
        if (inProgress(a)) g.fill(x0 + b.X(0.7f), y0 + ih - b.Y(1.5f), x0 + b.X(0.7f) + Math.round((w - b.X(1.4f)) * a.progress), y0 + ih, 0xFF86A8F5);
        g.fill(x0 + b.X(0.7f), y0 + ih, x0 + w - b.X(0.7f), y0 + h - b.Y(0.7f), 0xFF48494A);
        int ty = y0 + ih + b.Y(5);
        List<String> lines = ZText.wrap(font, a.name, w - b.X(6), ts);
        float startY = (y0 + ih + y0 + h) / 2f - (Math.min(2, lines.size()) - 1) * b.Y(4.5f);
        for (int i = 0; i < Math.min(2, lines.size()); i++) ZText.draw(g, font, lines.get(i), x0 + w / 2f, startY + i * b.Y(9), ts, 0xFFFFFFFF, true, false);
        b.hit(x0, y0, x0 + w, y0 + h, () -> minecraft.gui.setScreen(new Detail(this, a)));
    }

   /** Achievement art: gold frame when completed, darkened when not. */
    static void art(GuiGraphicsExtractor g, XboxLive.Achievement a, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        boolean gray = !a.done && !inProgress(a);
        ZFriends.avatarRect(g, a.icon, x0, y0, x1 - x0, y1 - y0, gray);
        if (!a.done) { if (gray) g.fill(x0, y0, x1, y1, 0x33000000); }
        else {
            int t = Math.max(1, (x1 - x0) / 60 + 1), c = 0xFFE3A92B, k = Math.max(3, (x1 - x0) / 18);
            g.fill(x0, y0, x1, y0 + t, c); g.fill(x0, y1 - t, x1, y1, c);
            g.fill(x0, y0, x0 + t, y1, c); g.fill(x1 - t, y0, x1, y1, c);
            g.fill(x0, y0, x0 + k, y0 + k, c); g.fill(x1 - k, y0, x1, y0 + k, c);
            g.fill(x0, y1 - k, x0 + k, y1, c); g.fill(x1 - k, y1 - k, x1, y1, c);
            g.fill(x0 + t, y0 + t, x0 + k - t, y0 + k - t, 0xFFF6D365); g.fill(x1 - k + t, y0 + t, x1 - t, y0 + k - t, 0xFFF6D365);
            g.fill(x0 + t, y1 - k + t, x0 + k - t, y1 - t, 0xFFF6D365); g.fill(x1 - k + t, y1 - k + t, x1 - t, y1 - t, 0xFFF6D365);
        }
    }

   private void drawPicker(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        b.begin(width, height, font, mouseX, mouseY);
        b.noBar = true;
        g.fill(0, 0, width, height, 0xB0000000);
        int x0 = b.X(122), x1 = b.X(358), y0 = b.Y(62), hy = b.Y(86), rowH = b.Y(24);
        int y1 = hy + FILTERS.length * rowH + b.Y(1);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), hy, 0xFF48494A);
        ZText.draw(g, font, L.t("Filter and Sort"), (x0 + x1) / 2f, (y0 + hy) / 2f + 0.5f, b.txt(), 0xFFFFFFFF, true, false);
        ZFriends.drawCross(g, b.X(346), (y0 + hy) / 2, b.Y(7));
        b.hit(b.X(337), y0, x1, hy, () -> picker = false);
        int y = hy + b.Y(1);
        for (int i = 0; i < FILTERS.length; i++) {
            int ry0 = y, ry1 = y + rowH - b.Y(1);
            boolean hov = b.over(x0, ry0, x1, ry1);
            g.fill(x0 + b.X(1), ry0, x1 - b.X(1), ry1, hov ? 0xFF6D6D6E : 0xFF5A5B5C);
            if (i == filter) {
                int o = Math.max(1, b.X(0.8f));
                g.fill(x0 + b.X(1), ry0, x1 - b.X(1), ry0 + o, 0xFFFFFFFF); g.fill(x0 + b.X(1), ry1 - o, x1 - b.X(1), ry1, 0xFFFFFFFF);
                g.fill(x0 + b.X(1), ry0, x0 + b.X(1) + o, ry1, 0xFFFFFFFF); g.fill(x1 - b.X(1) - o, ry0, x1 - b.X(1), ry1, 0xFFFFFFFF);
            }
            ZText.draw(g, font, L.t(FILTERS[i]), b.X(130.6f), (ry0 + ry1) / 2f + 0.5f, b.txt(), 0xFFFFFFFF, false, false);
            final int k = i;
            b.hit(x0, ry0, x1, ry1, () -> { filter = k; picker = false; scroll = 0; });
            y += rowH;
        }
    }

   @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (!b.click(e.x(), e.y()) && picker) picker = false;
        return true;
    }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (float) v * b.Y(18)));
        return true;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (picker) { if (k == ZKeys.ESC) picker = false; else nav.key(k, b.boxes, b.actions); return true; }
        if (nav.key(k, b.boxes, b.actions)) return true;
        if (k == ZKeys.ESC) { close(); return true; }
        return true;
    }

   public static class Detail extends Screen {
      private final Screen parent;
      private final XboxLive.Achievement a;
      private final ZB b = new ZB();
      private final ZNav nav = new ZNav();

      public Detail(Screen parent, XboxLive.Achievement a) {
            super(Component.literal(L.t("Achievement Details")));
            this.parent = parent;
            this.a = a;
        }

      @Override public boolean isPauseScreen() { return parent == null || parent.isPauseScreen(); }

      @Override
      public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
         try {
            if (this.parent != null) {
               this.parent.extractBackground(var1, -1, -1, var4);
               return;
            }
         } catch (Throwable throwable) {
         }

         if (!NoBlur.bg(this, var1, var4)) {
            super.extractBackground(var1, var2, var3, var4);
         }
      }

      private void close() { minecraft.gui.setScreen(parent); }

      @Override public void onClose() { close(); }

      @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
            super.extractRenderState(g, mouseX, mouseY, pt);
            b.begin(width, height, font, mouseX, mouseY);
            float ts = b.txt();
            boolean locked = !a.done, prog = inProgress(a), canTrack = locked && !prog;
            int x0 = b.X(87.5f), x1 = b.X(391.5f), y0 = b.Y(28), hy = b.Y(44);
            int bodyEnd = locked ? b.Y(180) : b.Y(139), y1 = bodyEnd + b.Y(prog ? 46 : 18);
            g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
            g.fill(x0 + b.X(0.7f), y0 + b.Y(0.7f), x1 - b.X(0.7f), hy, a.done ? 0xFF3C8527 : 0xFF5A5B5C);
            g.fill(x0 + b.X(0.7f), hy, x1 - b.X(0.7f), hy + b.Y(0.7f), a.done ? 0xFF50913D : 0xFF6D6D6E);
            g.fill(x0 + b.X(0.7f), hy + b.Y(0.7f), x1 - b.X(0.7f), bodyEnd, 0xFF313233);
            g.fill(x0 + b.X(0.7f), bodyEnd, x1 - b.X(0.7f), bodyEnd + b.Y(0.7f), 0xFF5A5B5C);
            int is = b.Y(9);
            if (a.done) {
                int cx = x0 + b.X(12), cy = (y0 + hy) / 2;
                if (!ZFriends.icon(g, "checkWhite", cx - is / 2, cy - is / 2, is, is)) ZText.draw(g, font, "✓", cx, cy, ts, 0xFFFFFFFF, true, false);
                ZText.draw(g, font, L.t("Completed"), x0 + b.X(20), (y0 + hy) / 2f + 0.5f, ts, 0xFFFFFFFF, false, false);
                String d = a.unlocked > 0 ? new java.text.SimpleDateFormat("MM/dd/yy").format(new java.util.Date(a.unlocked)) : "";
                float dw = font.width(d) * ZText.crisp(ts);
                ZText.draw(g, font, d, x1 - b.X(8) - dw, (y0 + hy) / 2f + 0.5f, ts, 0xFFFFFFFF, false, false);
            } else {
                int cx = x0 + b.X(12), cy = (y0 + hy) / 2;
                if (!ZFriends.icon(g, "lock-locked@0.5x.icon", cx - is / 2, cy - is / 2, is, is)) g.fill(cx - is / 3, cy - is / 4, cx + is / 3, cy + is / 3, 0xFFFFFFFF);
                ZText.draw(g, font, L.t("Locked"), x0 + b.X(20), (y0 + hy) / 2f + 0.5f, ts, 0xFFFFFFFF, false, false);
            }
            int ax0 = b.X(197.5f), ax1 = b.X(281.5f), ay0 = b.Y(53), ay1 = b.Y(102);
            if (a.done) art(g, a, ax0, ay0, ax1, ay1);
            else {
                g.fill(ax0, ay0, ax1, ay1, 0xFFD0D1D4);
                int fr = b.X(2);
                int cut = b.X(7);
                ZFriends.avatarRect(g, a.icon, ax0 + fr, ay0 + fr, ax1 - ax0 - 2 * fr, ay1 - ay0 - 2 * fr, true);
                g.fill(ax0, ay0, ax0 + cut, ay0 + cut, 0xFF313233); g.fill(ax1 - cut, ay0, ax1, ay0 + cut, 0xFF313233);
                g.fill(ax0, ay1 - cut, ax0 + cut, ay1, 0xFF313233); g.fill(ax1 - cut, ay1 - cut, ax1, ay1, 0xFF313233);
            }
            ZText.draw(g, font, a.name, width / 2f, b.Y(111), ZText.crisp(1.2f * b.uy()), 0xFFFFFFFF, true, false);
            int ty = b.Y(119);
            for (String line : ZText.wrap(font, a.desc, x1 - x0 - b.X(20), ZText.crisp(1.0f * b.uy()))) {
                ZText.draw(g, font, line, width / 2f, ty + b.Y(5), ZText.crisp(1.0f * b.uy()), 0xFFD0D1D4, true, false);
                ty += b.Y(10);
            }
            if (canTrack) b.button(g, b.X(97), b.Y(149), b.X(383), b.Y(171), L.t("Set as In Progress"), null, ZB.GREEN, false, () -> { track(a.id); pendingToast = L.t("Achievement in progress"); close(); });
            else if (prog) b.button(g, b.X(97), b.Y(149), b.X(383), b.Y(171), L.t("Remove from In Progress"), null, ZB.LIGHT, false, () -> { untrack(a.id); pendingToast = L.t("The achievement is no longer in progress"); close(); });
            if (prog) {
                int py = bodyEnd + b.Y(18);
                g.fill(x0 + b.X(0.7f), py - b.Y(0.5f), x1 - b.X(0.7f), py, 0xFF313233);
                ZText.draw(g, font, L.t("Progress"), x0 + b.X(6), py + b.Y(9), ts, 0xFFFFFFFF, false, false);
                String pv = a.target > 0 ? a.current + "/" + a.target : Math.round(a.progress * 100) + "%";
                float pw = font.width(pv) * ZText.crisp(ts);
                ZText.draw(g, font, pv, x1 - b.X(7) - pw, py + b.Y(9), ts, 0xFFFFFFFF, false, false);
                int bx0 = x0 + b.X(6), bx1 = x1 - b.X(6), by = py + b.Y(19);
                g.fill(bx0, by, bx1, by + b.Y(3), 0xFF48494A);
                g.fill(bx0, by, bx0 + Math.round((bx1 - bx0) * a.progress), by + b.Y(3), 0xFF86A8F5);
            }
            ZText.draw(g, font, L.t("Gamerscore"), x0 + b.X(6), bodyEnd + b.Y(9), ts, 0xFFFFFFFF, false, false);
            String sc = String.valueOf(a.score);
            float sw = font.width(sc) * ZText.crisp(ts);
            ZText.draw(g, font, sc, x1 - b.X(7) - sw, bodyEnd + b.Y(9), ts, 0xFFFFFFFF, false, false);
            int gs = b.Y(8);
            ZFriends.icon(g, "gamerscore_icon", Math.round(x1 - b.X(10) - sw - gs), bodyEnd + b.Y(9) - gs / 2, gs, gs);
            b.topBar(g, L.t("ACHIEVEMENT DETAILS"), this::close, false);
            nav.draw(g, b.boxes, Math.max(1, height / 270));
        }

      @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) { b.click(e.x(), e.y()); return true; }

      @Override
        public boolean keyPressed(KeyEvent e) {
            int k = e.key();
            if (nav.key(k, b.boxes, b.actions)) return true;
            if (k == ZKeys.ESC) { close(); return true; }
            return true;
        }
   }
}
