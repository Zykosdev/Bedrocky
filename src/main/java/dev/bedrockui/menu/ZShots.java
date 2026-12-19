package dev.bedrockui.menu;

import java.awt.Desktop;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZShots extends Screen {
   static final int GALLERY = 0;
   static final int PICK_PROFILE = 1;
   static final int PICK_FEATURED = 2;
   static final int DETAILS = 3;
   static final int FEATURED = 4;
   static final File DIR = new File("screenshots");
   private static final File FEATURED_FILE = new File("config", "orevista_featured.txt");
   static final File PROFILE_PREF = new File("config", "orevista_profile.txt");
   private final Screen parent;
   private final int mode;
   private final File shot;
   private final ZB b = new ZB();
   private final ZNav nav = new ZNav();
   private int filter;
   private int sort;
   private int picker = -1;
   private float scroll;
   private float maxScroll;
   private String note = "";
   private long noteAt;
   private static final SimpleDateFormat DATE = new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT);
   private static final SimpleDateFormat TIME = new SimpleDateFormat("h:mm a", new Locale("es", "ES"));
   private static final Map<String, Object> thumbs = new ConcurrentHashMap<>();
   private static final ExecutorService loader = Executors.newFixedThreadPool(2, var0 -> {
      Thread thread = new Thread(var0, "Orevista thumbnails");
      thread.setDaemon(true);
      return thread;
   });

   public ZShots(Screen parent, int mode) { this(parent, mode, null); }

   public ZShots(Screen parent, int mode, File shot) {
        super(Component.literal(L.t("Screenshots")));
        this.parent = parent;
        this.mode = mode;
        this.shot = shot;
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

   private void toast(String s) { note = s; noteAt = System.currentTimeMillis(); }

   // ================= data =================

    static List<File> all() {
        File[] fs = DIR.listFiles((d, n) -> n.toLowerCase().endsWith(".png") || n.toLowerCase().endsWith(".jpg"));
        List<File> l = new ArrayList<>();
        if (fs != null) for (File f : fs) l.add(f);
        l.sort((a, c) -> Long.compare(c.lastModified(), a.lastModified()));
        return l;
    }

   static List<String> featured() {
        List<String> l = new ArrayList<>();
        try { for (String s : Files.readAllLines(FEATURED_FILE.toPath())) if (!s.isBlank() && new File(DIR, s.trim()).isFile()) l.add(s.trim()); } catch (Throwable ignored) {}
        return l;
    }

   static void setFeatured(List<String> l) {
        try { FEATURED_FILE.getParentFile().mkdirs(); Files.write(FEATURED_FILE.toPath(), l); } catch (Throwable ignored) {}
    }

   static boolean isFeatured(File f) { return featured().contains(f.getName()); }

   private List<File> visible() {
        List<File> l = all();
        if (filter == 1) { List<String> fe = featured(); l.removeIf(f -> fe.contains(f.getName())); }
        if (sort == 1) java.util.Collections.reverse(l);
        return l;
    }

   static String date(File f) { Date d = new Date(f.lastModified()); return DATE.format(d) + L.t(" at ") + new SimpleDateFormat("h:mm a", L.locale()).format(d); }

   static ZFriends.Tex thumb(File f, int maxW) {
        String key = f.getPath() + "#" + maxW + "#" + f.lastModified();
        Object o = thumbs.get(key);
        if (o instanceof ZFriends.Tex t) return t;
        if (o instanceof BufferedImage img) {
            try { ZFriends.Tex t = ZFriends.upload(img, "shot_" + (ZFriends.texSeq++)); thumbs.put(key, t); return t; }
            catch (Throwable e) { thumbs.put(key, Boolean.FALSE); return null; }
        }
        if (o == null) {
            thumbs.put(key, Boolean.TRUE);
            loader.execute(() -> {
                try {
                    BufferedImage src = javax.imageio.ImageIO.read(f);
                    if (src == null) { thumbs.put(key, Boolean.FALSE); return; }
                    int w = Math.min(maxW, src.getWidth()), h = Math.round(src.getHeight() * (w / (float) src.getWidth()));
                    BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                    java.awt.Graphics2D g2 = img.createGraphics();
                    g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g2.drawImage(src, 0, 0, w, h, null);
                    g2.dispose();
                    thumbs.put(key, img);
                } catch (Throwable e) { thumbs.put(key, Boolean.FALSE); }
            });
        }
        return null;
    }

   // ================= drawing =================

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        super.extractRenderState(g, mouseX, mouseY, pt);
        b.begin(width, height, font, picker >= 0 ? -1 : mouseX, picker >= 0 ? -1 : mouseY);
        float ts = b.txt();
        String title;
        if (mode == DETAILS) { drawDetails(g, ts); title = L.t("SCREENSHOT DETAILS"); }
        else if (mode == FEATURED) { drawFeatured(g, ts); title = L.t("MANAGE SHOWCASE GALLERY"); }
        else {
            drawGrid(g, ts);
            title = mode == GALLERY ? L.t("SCREENSHOT GALLERY (") + all().size() + ")" : L.t("SELECT SCREENSHOT");
        }
        b.topBar(g, title, this::close, false);

        if (picker >= 0) drawPicker(g, mouseX, mouseY);
        else nav.draw(g, b.boxes, Math.max(1, height / 270));

        if (!note.isEmpty() && System.currentTimeMillis() - noteAt < 3000) {
            int w = Math.round(font.width(note) * ZText.crisp(ts)) + b.X(10);
            int x0 = width / 2 - w / 2, y0 = b.Y(244), y1 = b.Y(255.5f);
            g.fill(x0, y0, x0 + w, y1, 0xF0242526);
            ZText.draw(g, font, note, width / 2f, (y0 + y1) / 2f + 0.5f, ts, 0xFFFFFFFF, true, false);
        }
    }

   private void dropdown(GuiGraphicsExtractor g, int x0, int x1, String label, Runnable r) {
        int y0 = b.Y(30.5f), y1 = b.Y(53);
        b.elevated(g, x0, y0, x1, y1, ZB.LIGHT, b.over(x0, y0, x1, y1));
        ZText.fit(g, font, label, x0 + b.X(8), b.midY(y0, y1), x1 - x0 - b.X(24), b.txt(), 0xFF1E1E1F, false, false);
        ZGroup.drawChevron(g, x1 - b.X(14), Math.round(b.midY(y0, y1)), b.X(7), b.Y(4), 0xFF1E1E1F);
        b.hit(x0, y0, x1, y1, r);
    }

   private void drawGrid(GuiGraphicsExtractor g, float ts) {
        List<File> all = all(), vis = visible();
        int nf = 0; List<String> fe = featured();
        for (File f : all) if (!fe.contains(f.getName())) nf++;
        dropdown(g, b.X(11), b.X(146.5f), (filter == 0 ? L.t("Show All (") + all.size() + ")" : L.t("Unmarked (") + nf + ")"), () -> picker = 0);
        dropdown(g, b.X(151.5f), b.X(287.5f), sort == 0 ? L.t("@long|Newest to Oldest") : L.t("Oldest to Newest"), () -> picker = 1);
        int y0 = b.Y(30.5f), y1 = b.Y(53);
        if (mode == PICK_PROFILE) {
            b.button(g, b.X(350.5f), y0, b.X(469.5f), y1, L.t("Reset to Defaults"), null, ZB.LIGHT, false, () -> {
                try { Files.writeString(PROFILE_PREF.toPath(), "bedrock:screenshot_1-"); } catch (Throwable ignored) {}
                toast(L.t("Profile picture reset")); close();
            });
        } else if (mode == GALLERY) {
            int ax0 = b.X(293), ax1 = b.X(410.8f);
            b.elevated(g, ax0, y0, ax1, y1, ZB.LIGHT, b.over(ax0, y0, ax1, y1));
            int is = b.Y(11);
            imageIcon(g, ax0 + b.X(9), Math.round(b.midY(y0, y1)) - is / 2, is, false);
            ZText.fit(g, font, L.t("Manage Featured"), ax0 + b.X(9) + is + b.X(4), b.midY(y0, y1), ax1 - ax0 - is - b.X(20), ts, 0xFF1E1E1F, false, false);
            b.hit(ax0, y0, ax1, y1, () -> minecraft.gui.setScreen(new ZShots(this, FEATURED)));
            int ix0 = b.X(419), ix1 = b.X(441);
            b.elevated(g, ix0, y0, ix1, y1, ZB.LIGHT, b.over(ix0, y0, ix1, y1));
            infoIcon(g, (ix0 + ix1) / 2, Math.round(b.midY(y0, y1)), b.Y(10));
            b.hit(ix0, y0, ix1, y1, () -> picker = 4);
            int kx0 = b.X(447), kx1 = b.X(469);
            b.elevated(g, kx0, y0, kx1, y1, ZB.LIGHT, b.over(kx0, y0, kx1, y1));
            int kcx = (kx0 + kx1) / 2, kcy = Math.round(b.midY(y0, y1)), d = Math.max(2, b.Y(1.4f));
            for (int i = -1; i <= 1; i++) g.fill(kcx - d / 2, kcy + i * d * 2 - d / 2, kcx - d / 2 + d, kcy + i * d * 2 - d / 2 + d, 0xFF1E1E1F);
            b.hit(kx0, y0, kx1, y1, () -> picker = 2);
        }

        int top = b.Y(58), bottom = height;
        g.enableScissor(0, top, width, bottom);
        b.clipTop = top; b.clipBottom = bottom;
        int cw = b.X(111), pitchX = b.X(115), ch = b.Y(93.5f), pitchY = b.Y(98);
        int cols = Math.max(1, (width - b.X(21) + (pitchX - cw)) / pitchX);
        int y = b.Y(64.5f) - Math.round(scroll);
        if (vis.isEmpty()) {
            ZText.draw(g, font, all.isEmpty() ? L.t("You don't have any screenshots yet. Press F2 in-game to take one.") : L.t("No screenshots with this filter."), width / 2f, y + b.Y(20), ts, 0xFFFFFFFF, true, false);
        }
        for (int i = 0; i < vis.size(); i++) {
            File f = vis.get(i);
            int x0 = b.X(10.5f) + (i % cols) * pitchX, cy0 = y + (i / cols) * pitchY;
            if (cy0 > bottom || cy0 + ch < top) continue;
            card(g, f, x0, cy0, cw, fe.contains(f.getName()), ts);
            b.hit(x0, cy0, x0 + cw, cy0 + ch, () -> choose(f));
        }
        int rows = (vis.size() + cols - 1) / cols;
        float content = b.Y(64.5f) + rows * pitchY + b.Y(4) - top;
        b.clipTop = -1; b.clipBottom = Integer.MAX_VALUE;
        g.disableScissor();
        maxScroll = Math.max(0, content - (bottom - top));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        if (maxScroll > 0) b.scrollbar(g, b.X(472), top + b.Y(4), b.X(476), bottom - b.Y(4), scroll, maxScroll, bottom - top, content, false);
    }

   /** Card: picture, "Featured" tag and friends icon when featured, date below. */
    private void card(GuiGraphicsExtractor g, File f, int x0, int y0, int w, boolean feat, float ts) {
        int ih = b.Y(62.5f), y1 = y0 + b.Y(93.5f);
        boolean hov = b.over(x0, y0, x0 + w, y1) && picker < 0;
        g.fill(x0, y0, x0 + w, y1, hov ? 0xFFFFFFFF : 0xFF1E1E1F);
        int bx = Math.max(1, b.X(0.7f));
        ZFriends.Tex t = thumb(f, 384);
        if (t != null) ZPlay.drawCover(g, t.id(), x0 + bx, y0 + bx, w - 2 * bx, ih - bx, t.w(), t.h());
        else g.fill(x0 + bx, y0 + bx, x0 + w - bx, y0 + ih, 0xFF313233);
        g.fill(x0 + bx, y0 + ih, x0 + w - bx, y1 - bx, 0xFF48494A);
        int ty = y0 + ih + b.Y(4);
        for (String line : ZText.wrap(font, date(f), w - b.X(8), ts)) { ZText.draw(g, font, line, x0 + b.X(4.5f), ty + b.Y(5), ts, 0xFFFFFFFF, false, false); ty += b.Y(10.5f); }
        if (feat) {
            String tag = L.t("Featured");
            int tw = Math.round(font.width(tag) * ZText.crisp(ts)) + b.X(5);
            g.fill(x0 + w - bx - tw, y0 + bx, x0 + w - bx, y0 + bx + b.Y(9.5f), 0xFF5ED04A);
            ZText.draw(g, font, tag, x0 + w - bx - tw / 2f, y0 + bx + b.Y(4.75f) + 0.5f, ts, 0xFF1E1E1F, true, false);
            int ps = b.Y(18);
            g.fill(x0 + bx, y0 + ih - ps, x0 + bx + ps, y0 + ih, 0xFF313233);
            int is = b.Y(11);
            if (!ZFriends.icon(g, "people-tab@0.5x.icon", x0 + bx + (ps - is) / 2, y0 + ih - ps + (ps - is) / 2, is, is)) ZText.draw(g, font, "☺", x0 + bx + ps / 2f, y0 + ih - ps / 2f, ts, 0xFFFFFFFF, true, false);
        }
    }

   private void choose(File f) {
        if (mode == PICK_PROFILE) {
            try { PROFILE_PREF.getParentFile().mkdirs(); Files.writeString(PROFILE_PREF.toPath(), f.getName()); } catch (Throwable ignored) {}
            close();
        } else if (mode == PICK_FEATURED) {
            List<String> l = featured();
            if (!l.contains(f.getName())) { if (l.size() >= 5) l.remove(l.size() - 1); l.add(f.getName()); setFeatured(l); }
            close();
        } else minecraft.gui.setScreen(new ZShots(this, DETAILS, f));
    }

   // ---------- details ----------

    private void drawDetails(GuiGraphicsExtractor g, float ts) {
        if (shot == null || !shot.isFile()) { close(); return; }
        int px0 = b.X(10.9f), px1 = b.X(160.2f), py0 = b.Y(30), py1 = b.Y(125);
        g.fill(px0, py0, px1, py1, 0xFF1E1E1F);
        g.fill(px0 + b.X(0.7f), py0 + b.Y(0.7f), px1 - b.X(0.7f), py1 - b.Y(0.7f), 0xFF313233);
        int bx0 = b.X(18.8f), bx1 = b.X(152);
        b.button(g, bx0, b.Y(38.6f), bx1, b.Y(62.6f), L.t("Share"), null, ZB.GREEN, false, this::shareShot);
        b.button(g, bx0, b.Y(65.6f), bx1, b.Y(87.3f), L.t("@short|Full Screen"), null, ZB.LIGHT, false, () -> picker = 6);
        b.button(g, bx0, b.Y(91.3f), bx1, b.Y(113.7f), L.t("Manage"), null, ZB.LIGHT, false, () -> picker = 3);
        int ix0 = b.X(165.8f), ix1 = b.X(469.5f), iy0 = b.Y(30.6f), iy1 = b.Y(201.7f), fy1 = b.Y(222.8f);
        g.fill(ix0, iy0, ix1, fy1, 0xFF1E1E1F);
        ZFriends.Tex t = thumb(shot, 1280);
        if (t != null) ZPlay.drawCover(g, t.id(), ix0 + b.X(0.7f), iy0 + b.Y(0.7f), ix1 - ix0 - b.X(1.4f), iy1 - iy0 - b.Y(0.7f), t.w(), t.h());
        g.fill(ix0 + b.X(0.7f), iy1, ix1 - b.X(0.7f), fy1 - b.Y(0.7f), 0xFF48494A);
        ZText.draw(g, font, date(shot), ix0 + b.X(4), (iy1 + fy1) / 2f + 0.5f, ts, 0xFFFFFFFF, false, false);
        if (isFeatured(shot)) {
            String tag = L.t("Featured");
            int tw = Math.round(font.width(tag) * ZText.crisp(ts)) + b.X(5), tx1 = ix1 - b.X(3), my = (iy1 + fy1) / 2;
            g.fill(tx1 - tw, my - b.Y(5), tx1, my + b.Y(5), 0xFF5ED04A);
            ZText.draw(g, font, tag, tx1 - tw / 2f, my + 0.5f, ts, 0xFF1E1E1F, true, false);
            int is = b.Y(11);
            ZFriends.icon(g, "people-tab@0.5x.icon", tx1 - tw - b.X(3) - is, my - is / 2, is, is);
        }
    }

   private void shareShot() {
        try {
            BufferedImage img = javax.imageio.ImageIO.read(shot);
            java.awt.datatransfer.Transferable tr = new java.awt.datatransfer.Transferable() {
                public java.awt.datatransfer.DataFlavor[] getTransferDataFlavors() { return new java.awt.datatransfer.DataFlavor[] { java.awt.datatransfer.DataFlavor.imageFlavor }; }
                public boolean isDataFlavorSupported(java.awt.datatransfer.DataFlavor f) { return java.awt.datatransfer.DataFlavor.imageFlavor.equals(f); }
                public Object getTransferData(java.awt.datatransfer.DataFlavor f) { return img; }
            };
            java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(tr, null);
            toast(L.t("Screenshot copied: paste it in Discord, WhatsApp…"));
        } catch (Throwable t) { toast(L.t("Couldn't copy the screenshot")); System.out.println("[Orevista/Shots] share " + t); }
    }

   // ---------- featured gallery ----------

    private void drawFeatured(GuiGraphicsExtractor g, float ts) {
        int x0 = b.X(10.5f), x1 = b.X(469.5f);
        g.fill(x0, b.Y(25), x1, b.Y(38), 0xFF2E6BE5);
        ZText.draw(g, font, L.t("Your showcase gallery appears on your profile."), width / 2f, b.Y(31.5f), ts, 0xFFFFFFFF, true, false);
        List<String> fe = featured();
        // big slot + 4 small, like Bedrock
        int[][] r = {
            { b.X(10.5f), b.Y(42), b.X(256), b.Y(196) },
            { b.X(260), b.Y(42), b.X(362), b.Y(117) }, { b.X(366), b.Y(42), b.X(469.5f), b.Y(117) },
            { b.X(260), b.Y(121), b.X(362), b.Y(196) }, { b.X(366), b.Y(121), b.X(469.5f), b.Y(196) } };
        boolean addShown = false;
        for (int i = 0; i < 5; i++) {
            int[] q = r[i];
            boolean hov = b.over(q[0], q[1], q[2], q[3]);
            g.fill(q[0], q[1], q[2], q[3], hov ? 0xFFFFFFFF : 0xFF1E1E1F);
            g.fill(q[0] + b.X(0.7f), q[1] + b.Y(0.7f), q[2] - b.X(0.7f), q[3] - b.Y(0.7f), 0xFF313233);
            int lbl = b.Y(17);
            if (i < fe.size()) {
                File f = new File(DIR, fe.get(i));
                ZFriends.Tex t = thumb(f, i == 0 ? 960 : 384);
                if (t != null) ZPlay.drawCover(g, t.id(), q[0] + b.X(0.7f), q[1] + b.Y(0.7f), q[2] - q[0] - b.X(1.4f), q[3] - q[1] - lbl, t.w(), t.h());
                g.fill(q[0] + b.X(0.7f), q[3] - lbl, q[2] - b.X(0.7f), q[3] - b.Y(0.7f), 0xFF48494A);
                ZText.fit(g, font, L.t("Delete the screenshot"), q[0] + b.X(4), q[3] - lbl / 2f, q[2] - q[0] - b.X(8), ts, 0xFFFFFFFF, false, false);
                if (i == 0) {
                    String tag = L.t("Featured");
                    int tw = Math.round(font.width(tag) * ZText.crisp(ts)) + b.X(5);
                    g.fill(q[2] - b.X(0.7f) - tw, q[1] + b.Y(0.7f), q[2] - b.X(0.7f), q[1] + b.Y(10), 0xFF5ED04A);
                    ZText.draw(g, font, tag, q[2] - b.X(0.7f) - tw / 2f, q[1] + b.Y(5.3f), ts, 0xFF1E1E1F, true, false);
                }
                final String name = fe.get(i);
                b.hit(q[0], q[1], q[2], q[3], () -> { List<String> l = featured(); l.remove(name); setFeatured(l); toast(L.t("Removed from your showcase gallery")); });
            } else if (!addShown) {
                addShown = true;
                int is = b.Y(12);
                imageIcon(g, (q[0] + q[2]) / 2 - is / 2, (q[1] + q[3] - lbl) / 2 - is / 2, is, true);
                g.fill(q[0] + b.X(0.7f), q[3] - lbl, q[2] - b.X(0.7f), q[3] - b.Y(0.7f), 0xFF48494A);
                ZText.fit(g, font, L.t("Choose Screenshot"), q[0] + b.X(4), q[3] - lbl / 2f, q[2] - q[0] - b.X(8), ts, 0xFFFFFFFF, false, false);
                b.hit(q[0], q[1], q[2], q[3], () -> minecraft.gui.setScreen(new ZShots(this, PICK_FEATURED)));
            } else {
                int is = b.Y(10);
                imageIcon(g, (q[0] + q[2]) / 2 - is / 2, (q[1] + q[3]) / 2 - is / 2, is, false);
            }
        }
    }

   private void imageIcon(GuiGraphicsExtractor g, int x, int y, int s, boolean plus) {
        int t = Math.max(1, s / 10), col = 0xFFFFFFFF;
        g.fill(x, y, x + s, y + t, col); g.fill(x, y + s - t, x + s, y + s, col);
        g.fill(x, y, x + t, y + s, col); g.fill(x + s - t, y, x + s, y + s, col);
        for (int i = 0; i < s / 2; i++) g.fill(x + t + i, y + s - t - i / 2 - t, x + t + i + t, y + s - t, col);
        g.fill(x + s * 2 / 3 - t, y + s / 4, x + s * 2 / 3 + t, y + s / 4 + 2 * t, col);
        if (plus) { g.fill(x + s, y - t * 2, x + s + 3 * t, y - t, col); g.fill(x + s + t, y - 3 * t, x + s + 2 * t, y, col); }
    }

   private void infoIcon(GuiGraphicsExtractor g, int cx, int cy, int s) {
        int t = Math.max(1, s / 10), col = 0xFF1E1E1F;
        g.fill(cx - s / 2, cy - s / 2, cx + s / 2, cy - s / 2 + t, col); g.fill(cx - s / 2, cy + s / 2 - t, cx + s / 2, cy + s / 2, col);
        g.fill(cx - s / 2, cy - s / 2, cx - s / 2 + t, cy + s / 2, col); g.fill(cx + s / 2 - t, cy - s / 2, cx + s / 2, cy + s / 2, col);
        g.fill(cx - t / 2 - t / 2, cy - s / 4, cx + t, cy - s / 4 + t, col);
        g.fill(cx - t / 2, cy - s / 8, cx + t / 2 + t / 2, cy + s / 4, col);
    }

   // ---------- pickers and dialogs ----------

    private void drawPicker(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        b.begin(width, height, font, mouseX, mouseY);
        b.noBar = true;
        if (picker == 6) {   // fullscreen
            g.fill(0, 0, width, height, 0xFF000000);
            ZFriends.Tex t = thumb(shot, 1920);
            if (t != null) {
                float sc = Math.min(width / (float) t.w(), height / (float) t.h());
                int w = Math.round(t.w() * sc), h = Math.round(t.h() * sc);
                ZPlay.drawTexture(g, t.id(), (width - w) / 2, (height - h) / 2, w, h);
            }
            b.hit(0, 0, width, height, () -> picker = -1);
            return;
        }
        g.fill(0, 0, width, height, 0xB0000000);
        String title; String[] opts; int sel = -1; Runnable[] acts;
        switch (picker) {
            case 0 -> {
                List<String> fe = featured(); int all = all().size(), nf = 0;
                for (File f : all()) if (!fe.contains(f.getName())) nf++;
                title = L.t("Filter Options"); opts = new String[] { L.t("Show All (") + all + ")", L.t("Unmarked (") + nf + ")" }; sel = filter;
                acts = new Runnable[] { () -> filter = 0, () -> filter = 1 };
            }
            case 1 -> {
                title = L.t("Sort Options"); opts = new String[] { L.t("@long|Newest to Oldest"), L.t("Oldest to Newest") }; sel = sort;
                acts = new Runnable[] { () -> sort = 0, () -> sort = 1 };
            }
            case 2 -> {
                title = L.t("Manage Gallery"); opts = new String[] { L.t("Go to Storage Settings") };
                acts = new Runnable[] { this::openFolder };
            }
            case 3 -> {
                boolean fe = isFeatured(shot);
                title = L.t("Manage");
                opts = new String[] { L.t("Go to Storage Settings"), fe ? L.t("Remove from Featured") : L.t("Mark as Featured"), L.t("Delete Screenshot"), L.t("Set as World Thumbnail") };
                acts = new Runnable[] { this::openFolder, () -> toggleFeatured(shot), () -> picker = 5, this::setWorldIcon };
            }
            case 4 -> { drawInfo(g); return; }
            default -> { drawConfirm(g); return; }
        }
        int x0 = b.X(122), x1 = b.X(358), y0 = b.Y(98), hy = b.Y(122), rowH = b.Y(24);
        int y1 = hy + opts.length * rowH + b.Y(1);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), hy, 0xFF48494A);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), y0 + b.Y(2), 0xFF5A5B5C);
        ZText.draw(g, font, title, (x0 + x1) / 2f, (y0 + hy) / 2f + 0.5f, b.txt(), 0xFFFFFFFF, true, false);
        ZFriends.drawCross(g, b.X(346), (y0 + hy) / 2, b.Y(7));
        b.hit(b.X(337), y0, x1, hy, () -> picker = -1);
        int y = hy + b.Y(1);
        for (int i = 0; i < opts.length; i++) {
            int ry0 = y, ry1 = y + rowH - b.Y(1);
            boolean hov = b.over(x0, ry0, x1, ry1);
            g.fill(x0 + b.X(1), ry0, x1 - b.X(1), ry1, hov ? 0xFF6D6D6E : 0xFF5A5B5C);
            if (i == sel) {
                int o = Math.max(1, b.X(0.8f));
                g.fill(x0 + b.X(1), ry0, x1 - b.X(1), ry0 + o, 0xFFFFFFFF); g.fill(x0 + b.X(1), ry1 - o, x1 - b.X(1), ry1, 0xFFFFFFFF);
                g.fill(x0 + b.X(1), ry0, x0 + b.X(1) + o, ry1, 0xFFFFFFFF); g.fill(x1 - b.X(1) - o, ry0, x1 - b.X(1), ry1, 0xFFFFFFFF);
                int cw = b.X(8), ch = b.Y(6), ccx = x1 - b.X(14), ccy = (ry0 + ry1) / 2;
                if (!ZFriends.icon(g, "checkmark@0.5x.icon", ccx - cw / 2, ccy - ch / 2, cw, ch)) ZText.draw(g, font, "✓", ccx, ccy, b.txt(), 0xFFFFFFFF, true, false);
            }
            ZText.draw(g, font, opts[i], b.X(130.6f), (ry0 + ry1) / 2f + 0.5f, b.txt(), 0xFFFFFFFF, false, false);
            final Runnable a = acts[i];
            final boolean keep = picker == 3 && i == 2;
            b.hit(x0, ry0, x1, ry1, () -> { if (!keep) picker = -1; a.run(); scroll = 0; });
            y += rowH;
        }
    }

   private void drawInfo(GuiGraphicsExtractor g) {
        int x0 = b.X(122), x1 = b.X(358), y0 = b.Y(90), hy = b.Y(112), y1 = b.Y(176);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), hy, 0xFF48494A);
        g.fill(x0 + b.X(1), hy, x1 - b.X(1), y1 - b.Y(1), 0xFF313233);
        ZText.draw(g, font, L.t("How Screenshots Work"), (x0 + x1) / 2f, (y0 + hy) / 2f + 0.5f, b.txt(), 0xFFFFFFFF, true, false);
        ZFriends.drawCross(g, b.X(346), (y0 + hy) / 2, b.Y(7));
        b.hit(b.X(337), y0, x1, hy, () -> picker = -1);
        int kx = width / 2 - b.X(6);
        b.keycap(g, kx, hy + b.Y(5), kx + b.X(12), hy + b.Y(16), false);
        ZText.draw(g, font, "F2", width / 2f, hy + b.Y(10), ZText.crisp(0.6f * b.uy()), 0xFF1E1E1F, true, true);
        int ty = hy + b.Y(20);
        for (String line : ZText.wrap(font, L.t("While in-game, use the camera button in the game menu to take a screenshot, or press the assigned keyboard key (F2 by default)."), x1 - x0 - b.X(14), b.txt())) {
            ZText.draw(g, font, line, x0 + b.X(7), ty + b.Y(5), b.txt(), 0xFFFFFFFF, false, false);
            ty += b.Y(10);
        }
    }

   private void drawConfirm(GuiGraphicsExtractor g) {
        int x0 = b.X(122), x1 = b.X(358), y0 = b.Y(90), hy = b.Y(112), y1 = b.Y(178);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), hy, 0xFF48494A);
        g.fill(x0 + b.X(1), hy, x1 - b.X(1), y1 - b.Y(1), 0xFF313233);
        ZText.draw(g, font, L.t("Delete Screenshot?"), (x0 + x1) / 2f, (y0 + hy) / 2f + 0.5f, b.txt(), 0xFFFFFFFF, true, false);
        ZText.draw(g, font, L.t("It will be permanently deleted from your screenshots folder."), (x0 + x1) / 2f, hy + b.Y(14), b.txt(), 0xFFD0D1D4, true, false);
        b.button(g, x0 + b.X(8), y1 - b.Y(30), (x0 + x1) / 2 - b.X(2), y1 - b.Y(8), L.t("@previous|Back"), null, ZB.LIGHT, false, () -> picker = -1);
        b.button(g, (x0 + x1) / 2 + b.X(2), y1 - b.Y(30), x1 - b.X(8), y1 - b.Y(8), L.t("Delete"), null, ZB.RED, false, () -> {
            List<String> l = featured(); l.remove(shot.getName()); setFeatured(l);
            boolean ok = shot.delete();
            picker = -1;
            if (ok) close(); else toast(L.t("Couldn't delete"));
        });
    }

   private void toggleFeatured(File f) {
        List<String> l = featured();
        if (l.contains(f.getName())) { l.remove(f.getName()); toast(L.t("Removed from Featured")); }
        else { if (l.size() >= 5) l.remove(l.size() - 1); l.add(0, f.getName()); toast(L.t("Marked as Featured")); }
        setFeatured(l);
    }

   private void openFolder() {
        DIR.mkdirs();
        try { Class.forName("com.mojang.blaze3d.Blaze3D").getMethod("openUri", java.net.URI.class).invoke(null, DIR.getAbsoluteFile().toURI()); }
        catch (Throwable t) { try { java.awt.Desktop.getDesktop().open(DIR.getAbsoluteFile()); } catch (Throwable ignored) {} }
    }

   /** Java worlds use icon.png (64x64): the capture becomes the picture of your most recently played world. */
    private void setWorldIcon() {
        File[] worlds = new File("saves").listFiles(File::isDirectory);
        if (worlds == null || worlds.length == 0) { toast(L.t("You don't have any worlds")); return; }
        File latest = null;
        for (File w : worlds) { File lvl = new File(w, "level.dat"); if (lvl.isFile() && (latest == null || lvl.lastModified() > new File(latest, "level.dat").lastModified())) latest = w; }
        if (latest == null) { toast(L.t("You don't have any worlds")); return; }
        try {
            BufferedImage src = javax.imageio.ImageIO.read(shot);
            int s = Math.min(src.getWidth(), src.getHeight());
            BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(src, 0, 0, 64, 64, (src.getWidth() - s) / 2, (src.getHeight() - s) / 2, (src.getWidth() + s) / 2, (src.getHeight() + s) / 2, null);
            g2.dispose();
            File icon = new File(latest, "icon.png");
            if (icon.exists()) Files.copy(icon.toPath(), new File(latest, "icon.png.respaldo").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            javax.imageio.ImageIO.write(img, "png", icon);
            toast(L.t("It's now the thumbnail of \"") + latest.getName() + "\"");
        } catch (Throwable t) { toast(L.t("Couldn't change the thumbnail")); }
    }

   // ================= input =================

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (!b.click(e.x(), e.y()) && picker >= 0) picker = -1;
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
        if (picker >= 0) { if (k == ZKeys.ESC) picker = -1; else nav.key(k, b.boxes, b.actions); return true; }
        if (nav.key(k, b.boxes, b.actions)) return true;
        if (k == ZKeys.ESC) { close(); return true; }
        return true;
    }
}
