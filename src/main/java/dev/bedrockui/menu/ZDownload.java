package dev.bedrockui.menu;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLongArray;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZDownload extends Screen {
   private final Screen store;
   private final Screen backdrop;
   private final String name;
   private final Set<Integer> before = new HashSet<>();
   private Integer id;
   private long done;
   private long total;
   private boolean over;
   private boolean finished;
   private final ZB b = new ZB();
   private final long opened = System.currentTimeMillis();
   private final boolean local;
   AtomicLongArray own;
   Runnable ownStop;

   public ZDownload(Screen store, Screen backdrop, String name, boolean local) {
        super(Component.literal(name));
        this.store = store; this.backdrop = backdrop; this.name = name; this.local = local;
        for (Object d : downloads()) try { before.add((Integer) call(d, "id")); } catch (Throwable ignored) {}
    }

   private static Object api() throws Exception { return Class.forName("dev.moon.hotwire.api.HotwireApi").getMethod("getInstance").invoke(null); }

   private static Object call(Object var0, String var1, Object... var2) throws Exception {
      return ZHot.call(var0, var1, var2);
   }

   private static List<?> downloads() {
        try { return (List<?>) call(api(), "getStoreDownloads"); } catch (Throwable t) { return List.of(); }
    }

   /** The Marketplace finished (or failed): back to it. */
    public void finish() {
        finished = true;
        if (minecraft != null && minecraft.gui.screen() == this) minecraft.gui.setScreen(store);
    }

   @Override public boolean isPauseScreen() { return false; }

   @Override public void onClose() { minecraft.gui.setScreen(store); }

   @Override
    public void tick() {
        if (own != null) { done = own.get(0); total = own.get(1); over = own.get(2) == 1; return; }
        // the newest download that was not there before this window opened
        for (Object d : downloads()) {
            try {
                int i = (Integer) call(d, "id");
                if (before.contains(i)) continue;
                if (id == null || i == id) {
                    id = i;
                    done = (Long) call(d, "done"); total = (Long) call(d, "total"); over = (Boolean) call(d, "over");
                }
            } catch (Throwable ignored) {}
        }
    }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      try {
         if (this.backdrop != null) {
            this.backdrop.extractBackground(var1, -1, -1, var4);
         } else if (!NoBlur.bg(this, var1, var4)) {
            super.extractBackground(var1, var2, var3, var4);
         }
      } catch (Throwable throwable) {
      }
   }

   private static String mb(long bytes) { return String.format(java.util.Locale.ROOT, "%.1fMB", bytes / 1048576.0); }

   @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        b.begin(width, height, font, mx, my);
        float u = height / 270f;
        int e = Math.max(1, Math.round(u)), e2 = Math.max(1, Math.round(2 * u));
        // Bedrock's logo above the window
        float lw = 263 * u;
        ZTitle.drawLogoAt(g, width / 2f, 27 * u, lw, lw * 0.1885f);
        // the light popup: 1u black outline, 2u white top / left, 2u grey bottom / right, #C6C6C6 body
        int x0 = Math.round(width / 2f - 133 * u), x1 = Math.round(width / 2f + 133 * u), y0 = Math.round(88 * u), y1 = Math.round(182 * u);
        g.fill(x0, y0, x1, y1, 0xFF000000);
        g.fill(x0 + e, y0 + e, x1 - e, y1 - e, 0xFF555555);
        g.fill(x0 + e, y0 + e, x1 - e - e2, y1 - e - e2, 0xFFFFFFFF);
        g.fill(x0 + e + e2, y0 + e + e2, x1 - e - e2, y1 - e - e2, 0xFFC6C6C6);
        // title + x
        boolean importing = over || (total > 0 && done >= total) || (local && own == null && id == null && System.currentTimeMillis() - opened > 1500);
        String title = importing ? L.t("Step 2 of 2: Importing content") : L.t("Step 1 of 2: Downloading content");
        float ts = ZText.crisp(1.0f * u);
        ZText.draw(g, font, title, width / 2f, 99.5f * u, ts, 0xFF4C4C4C, true, false);
        float cx = x1 - 12 * u, cy = 100 * u;
        boolean xh = mx >= cx - 6 * u && mx < cx + 6 * u && my >= cy - 6 * u && my < cy + 6 * u;
        ZText.draw(g, font, "x", cx, cy, ts, xh ? 0xFF1E1E1E : 0xFF4C4C4C, true, false);
        b.hit(Math.round(cx - 6 * u), Math.round(cy - 6 * u), Math.round(cx + 6 * u), Math.round(cy + 6 * u), this::onClose);
        // the dark box: inset (dark top / left, white bottom / right)
        int bx0 = Math.round(width / 2f - 126.5f * u), bx1 = Math.round(width / 2f + 126.5f * u), by0 = Math.round(110 * u), by1 = Math.round(141.5f * u);
        g.fill(bx0, by0, bx1, by1, 0xFFFFFFFF);
        g.fill(bx0, by0, bx1 - e, by1 - e, 0xFF393939);
        g.fill(bx0 + e, by0 + e, bx1 - e, by1 - e, 0xFF181210);
        String left = total > 0 || (own != null && done > 0) ? mb(done) : (importing ? "" : L.t("Getting ready…"));
        ZText.draw(g, font, left, bx0 + 2.5f * u, 127.5f * u, ts, 0xFFFFFFFF, false, false);
        if (total > 0) { String r = mb(total); ZText.draw(g, font, r, bx1 - 2.5f * u - font.width(r) * ts, 127.5f * u, ts, 0xFFFFFFFF, false, false); }
        // Bedrock's segmented green bar: 10u segments with 1u gaps, three shades
        float frac = total > 0 ? Math.min(1f, done / (float) total) : importing ? 1f : (System.currentTimeMillis() % 1500) / 1500f * 0.15f;
        int gx0 = Math.round(bx0 + 3 * u), gx1 = Math.round(bx1 - 3 * u), gy0 = Math.round(134 * u), gy1 = Math.round(137 * u);
        int fillTo = gx0 + Math.round((gx1 - gx0) * frac);
        int seg = Math.round(10 * u), gap = Math.max(1, Math.round(u));
        for (int x = gx0; x < gx1; x += seg + gap) {
            int xe = Math.min(gx1, x + seg);
            boolean full = x < fillTo;
            int xa = full ? Math.min(xe, fillTo) : x;
            int h3 = Math.max(1, (gy1 - gy0) / 3);
            if (full) {
                g.fill(x, gy0, xa, gy0 + h3, 0xFF5E9333);
                g.fill(x, gy0 + h3, xa, gy1 - h3, 0xFF9DDA6B);
                g.fill(x, gy1 - h3, xa, gy1, 0xFF609238);
            }
            if (xa < xe) {
                g.fill(xa, gy0, xe, gy0 + h3, 0xFF1F3315);
                g.fill(xa, gy0 + h3, xe, gy1 - h3, 0xFF2E4D20);
                g.fill(xa, gy1 - h3, xe, gy1, 0xFF1F3315);
            }
        }
        // Cancel
        int cx0 = bx0, cx1 = bx1, cy0 = Math.round(146 * u), cy1 = Math.round(174.5f * u);
        boolean hov = mx >= cx0 && mx < cx1 && my >= cy0 && my < cy1 && !importing;
        g.fill(cx0, cy0, cx1, cy1, 0xFF131313);
        g.fill(cx0 + e, cy0 + e, cx1 - e, cy1 - e, importing ? 0xFF8B8B8D : hov ? 0xFFB1B2B5 : 0xFFC6C6C6);
        g.fill(cx0 + e, cy0 + e, cx1 - e, cy0 + 2 * e, importing ? 0xFF9A9A9C : 0xFFF7F7F7);
        g.fill(cx0 + e, cy1 - 2 * e, cx1 - e, cy1 - e, 0xFF656465);
        ZText.draw(g, font, L.t("Cancel"), (cx0 + cx1) / 2f, (cy0 + cy1) / 2f - u * 0.5f, ts, importing ? 0xFFB0B0B0 : 0xFF4C4C4C, true, false);
        if (!importing) b.hit(cx0, cy0, cx1, cy1, this::cancel);
    }

   private void cancel() {
        try { if (own != null && ownStop != null) ownStop.run(); else if (id != null) call(api(), "stopDownload", id); } catch (Throwable t) { System.out.println("[Orevista/Download] stop " + t); }
        ZBanner.show(String.format(L.t("Download canceled: %s"), name));
        minecraft.gui.setScreen(store);
    }

   @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) { if (b.click(e.x(), e.y())) ZSound.click(); return true; }

   @Override
    public boolean keyPressed(KeyEvent e) { if (e.key() == ZKeys.ESC) { onClose(); return true; } return true; }
}
