package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZPeople extends Screen {
   private final Screen parent;
   private final ZB b = new ZB();
   private final ZNav nav = new ZNav();
   private final StringBuilder query = new StringBuilder();
   private boolean focus;
   private boolean showResults;
   private boolean openRec = true;
   private boolean openRecent;
   private boolean openFollowers;
   private int recShown = 5;
   private float scroll;
   private float maxScroll;
   private boolean dragging;
   private int[] bar;
   private String note = "";
   private long noteAt;
   private boolean[][] qr;
   private String qrFor = "";

   public ZPeople(Screen parent, boolean focusSearch) {
        super(Component.literal(L.t("Find People")));
        this.parent = parent;
        this.focus = focusSearch;
        XboxLive.loadPeople();
    }

   @Override public boolean isPauseScreen() { return parent == null || parent.isPauseScreen(); }

   Screen parentScreen() { return parent; }

   @Override protected void init() { if (focus) textInput(true); }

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

   private void close() { textInput(false); minecraft.gui.setScreen(parent); }

   @Override public void onClose() { close(); }

   private void textInput(boolean on) {
        try {
            for (Method m : minecraft.getClass().getMethods())
                if (m.getName().equals("onTextInputFocusChange") && m.getParameterCount() == 2) { m.invoke(minecraft, this, on); return; }
        } catch (Throwable ignored) {}
    }

   private void setFocus(boolean on) { focus = on; textInput(on); }

   private void toast(String s) { note = s; noteAt = System.currentTimeMillis(); }

   private void clip(String s) {
        try { Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft); kh.getClass().getMethod("setClipboard", String.class).invoke(kh, s); }
        catch (Throwable ignored) {}
    }

   private void share(String var1) {
      String s = profileLink(var1);
      ZBuild.share(var1, s, var2x -> {
         if (!var2x) {
            this.minecraft.execute(() -> {
               this.clip(s);
               this.toast(L.t("Profile link copied"));
            });
         }
      });
   }

   private static String profileLink(String gt) { return ZBuild.profileLink(gt); }

   // ================= drawing =================

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        super.extractRenderState(g, mouseX, mouseY, pt);
        { String fe = XboxLive.takeFriendError(); if (fe != null) toast(fe); }
        b.begin(width, height, font, mouseX, mouseY);
        float ts = b.txt();
        String gt = XboxLive.myGamertag;

        // ---- left card: QR, gamertag, COMPARTIR, Copiar gamertag ----
        int lx0 = b.X(5.3f), lx1 = b.X(179.7f), ly0 = b.Y(29), ly1 = b.Y(196.8f);
        g.fill(lx0, ly0, lx1, ly1, 0xFF1E1E1F);
        g.fill(lx0 + b.X(1), ly0 + b.Y(1), lx1 - b.X(1), ly1 - b.Y(1), 0xFF313233);
        drawQr(g, gt, b.X(52), b.Y(37.3f), b.Y(80.6f));
        ZText.fit(g, font, gt, (lx0 + lx1) / 2f, b.Y(128), lx1 - lx0 - b.X(10), b.big(), 0xFFFFFFFF, true, false);
        b.button(g, b.X(14.5f), b.Y(138.5f), b.X(170.1f), b.Y(161), L.t("SHARE"), null, gt.isEmpty() ? ZB.DISABLED : ZB.GREEN, true,
            () -> share(gt));
        b.button(g, b.X(14.5f), b.Y(164.5f), b.X(170.1f), b.Y(187), L.t("Copy Gamertag"), null, gt.isEmpty() ? ZB.DISABLED : ZB.LIGHT, false,
            () -> { clip(gt); toast(L.t("Gamertag copied")); });

        // ---- list (drawn first so the search panel covers it while scrolling) ----
        int lt = b.Y(80.5f), lb = height;
        g.enableScissor(b.X(182), lt, b.X(476), lb);
        b.clipTop = lt; b.clipBottom = lb;
        float content = drawList(g, b.Y(85.7f) - Math.round(scroll));
        b.clipTop = -1; b.clipBottom = Integer.MAX_VALUE;
        g.disableScissor();
        maxScroll = Math.max(0, content - (lb - b.Y(85.7f)) + b.Y(4));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        bar = b.scrollbar(g, b.X(469.5f), b.Y(85.7f), b.X(474.1f), lb, scroll, maxScroll, lb - b.Y(85.7f), content, dragging);

        // ---- search panel ----
        int px0 = b.X(182.3f), px1 = b.X(474.1f), py0 = b.Y(29), py1 = b.Y(80);
        g.fill(px0, py0, px1, py1, 0xFF1E1E1F);
        g.fill(px0 + b.X(1), py0 + b.Y(1), px1 - b.X(1), py1 - b.Y(1), 0xFF48494A);
        g.fill(px0 + b.X(1), py0 + b.Y(1), px1 - b.X(1), py0 + b.Y(2), 0xFF5A5B5C);
        ZText.draw(g, font, L.t("Search for players by gamertag"), b.X(190.9f), b.Y(41), ts, 0xFFE6E8EB, false, false);
        int fx0 = b.X(190.9f), fx1 = b.X(465.9f), fy0 = b.Y(50), fy1 = b.Y(74.2f);
        if (focus) { int o = Math.max(1, b.X(1.5f)); g.fill(fx0 - o, fy0 - o, fx1 + o, fy1 + o, 0xFFFFFFFF); }
        g.fill(fx0, fy0, fx1, fy1, 0xFF1E1E1F);
        g.fill(fx0 + b.X(1), fy0 + b.Y(1), fx1 - b.X(1), fy1 - b.Y(1), 0xFF313233);
        boolean ph = query.length() == 0;
        if (ph && !focus) {
            int isz = b.Y(12);
            ZFriends.drawSearchGlyph(g, b.X(197.8f), (fy0 + fy1) / 2 - isz / 2, isz);
            ZText.draw(g, font, L.t("Find People"), b.X(214), (fy0 + fy1) / 2f + 0.5f, ts, 0xFFB1B2B5, false, false);
        } else {
            String shown = query + (focus && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
            ZSel.markText(g, this, focus, font, shown, query.toString(), b.X(197.8f), (fy0 + fy1) / 2f + 0.5f, ts);
            ZText.draw(g, font, shown, b.X(197.8f), (fy0 + fy1) / 2f + 0.5f, ts, 0xFFFFFFFF, false, false);
        }
        b.hit(fx0, fy0, fx1, fy1, () -> setFocus(true));

        b.topBar(g, L.t("FIND PEOPLE"), this::close, false);

        if (!note.isEmpty() && System.currentTimeMillis() - noteAt < 3000) {
            int w = Math.round(font.width(note) * ZText.crisp(ts)) + b.X(10);
            int x0 = width / 2 - w / 2, y0 = b.Y(244), y1 = b.Y(256);
            g.fill(x0, y0, x0 + w, y1, 0xE0242526);
            ZText.draw(g, font, note, width / 2f, (y0 + y1) / 2f + 0.5f, ts, 0xFFFFFFFF, true, false);
        }
        nav.draw(g, b.boxes, Math.max(1, height / 270));
    }

   private void drawQr(GuiGraphicsExtractor g, String gt, int x, int y, int size) {
        if (gt.isEmpty()) return;
        if (!gt.equals(qrFor)) { qr = ZQr.encode(profileLink(gt)); qrFor = gt; }
        if (qr == null) return;
        int n = qr.length;
        for (int r = 0; r < n; r++)
            for (int c = 0; c < n; c++)
                if (qr[r][c]) g.fill(x + c * size / n, y + r * size / n, x + (c + 1) * size / n, y + (r + 1) * size / n, 0xFFFFFFFF);
    }

   /** Returns content height. */
    private float drawList(GuiGraphicsExtractor g, int y0) {
        int y = y0;
        if (XboxLive.state != XboxLive.State.READY) {
            ZText.draw(g, font, L.t("Sign in to Xbox from the Social panel to find people."), b.X(324), y + b.Y(14), b.txt(), 0xFFFFFFFF, true, false);
            return b.Y(30);
        }
        if (showResults) {
            List<XboxLive.Person> res = XboxLive.results;
            if (XboxLive.searching || res == null) { y = header(g, y, L.t("Searching…"), null, null); return y - y0; }
            y = header(g, y, L.t("Search Results (") + res.size() + ")", null, null);
            if (res.isEmpty()) {
                ZText.draw(g, font, L.t("No one was found with that gamertag."), b.X(324), y + b.Y(12), b.txt(), 0xFFFFFFFF, true, false);
                return y + b.Y(24) - y0;
            }
            for (XboxLive.Person p : res) y = person(g, y, p);
            return y - y0;
        }
        List<XboxLive.Person> rec = XboxLive.recommended, recent = XboxLive.recent, fol = XboxLive.followers;
        boolean loading = XboxLive.loadingPeople && rec == null;
        y = header(g, y, L.t("Suggested Friends"), openRec, () -> openRec = !openRec);
        if (openRec) {
            if (loading) { ZText.draw(g, font, L.t("Loading…"), b.X(324), y + b.Y(10), b.txt(), 0xFFB1B2B5, true, false); y += b.Y(22); }
            else if (rec != null) {
                int n = Math.min(recShown, rec.size());
                for (int i = 0; i < n; i++) y = person(g, y, rec.get(i));
                if (rec.size() > 5) {
                    int by1 = y + b.Y(20.4f);
                    b.button(g, b.X(182.9f), y, b.X(321.5f), by1, L.t("Back to Top"), null, ZB.LIGHT, false, () -> scroll = 0);
                    b.button(g, b.X(327.4f), y, b.X(465.9f), by1, L.t("Load More Results"), null, n < rec.size() ? ZB.LIGHT : ZB.DISABLED, false, () -> recShown += 5);
                    y = by1;
                }
            }
            y += b.Y(7.9f);
        } else y += b.Y(5.6f);
        int nr = recent == null ? 0 : recent.size();
        y = header(g, y, L.t("Recently Played With (") + nr + ")", openRecent, () -> openRecent = !openRecent);
        if (openRecent && recent != null) for (XboxLive.Person p : recent) y = person(g, y, p);
        y += b.Y(5.6f);
        int nf = fol == null ? 0 : fol.size();
        y = header(g, y, L.t("Followers (") + nf + ")", openFollowers, () -> openFollowers = !openFollowers);
        if (openFollowers && fol != null) for (XboxLive.Person p : fol) y = person(g, y, p);
        return y + b.Y(4) - y0;
    }

   /** Dark section header with the title and an up/down chevron. */
    private int header(GuiGraphicsExtractor g, int y, String title, Boolean open, Runnable toggle) {
        int x0 = b.X(182.3f), x1 = b.X(465.9f), y1 = y + b.Y(22.1f);
        boolean hov = toggle != null && b.over(x0, y, x1, y1);
        g.fill(x0, y, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y + b.Y(1), x1 - b.X(1), y1 - b.Y(1), hov ? 0xFF3A3B3C : 0xFF313233);
        ZText.draw(g, font, title, b.X(190.9f), (y + y1) / 2f + 0.5f, b.txt(), 0xFFFFFFFF, false, false);
        if (open != null) {
            int cw = b.X(7), ch = b.Y(4), cx = b.X(452.4f), cy = (y + y1) / 2;
            if (!ZFriends.icon(g, open ? "chevron-up@0.5x.icon" : "chevron-down@0.5x.icon", cx - cw / 2, cy - ch / 2, cw, ch))
                ZText.draw(g, font, open ? "^" : "v", cx, cy, b.txt(), 0xFFFFFFFF, true, false);
        }
        if (toggle != null) b.hit(x0, y, x1, y1, toggle);
        return y1 + b.Y(1.6f);
    }

   /** Person row: avatar, gamertag (+ status) and the action tile on the right. */
    private int person(GuiGraphicsExtractor g, int y, XboxLive.Person p) {
        int x0 = b.X(182.9f), xm = b.X(431.4f), xb = b.X(432f), x1 = b.X(465.9f), y1 = y + b.Y(33.3f);
        if (y1 >= b.clipTop && y <= b.clipBottom) {
            b.elevated(g, x0, y, xm, y1, ZB.DARK, false);
            int as = b.Y(25.7f), ax = b.X(187), ay = y + b.Y(3.9f);
            g.fill(ax - b.X(0.7f), ay - b.Y(0.7f), ax + as + b.X(0.7f), ay + as + b.Y(0.7f), 0xFF1E1E1F);
            if (!ZFriends.avatar(g, p.pic, ax, ay, as)) ZFriends.greyHead(g, ax, ay, as);
            b.hit(x0, y, xm, y1, () -> { textInput(false); minecraft.gui.setScreen(new ZProfile(this, p)); });
            String sub = p.friend() ? L.t("Friends") : p.following ? L.t("Request sent") : null;
            float maxW = xm - b.X(222);
            if (sub == null) ZText.fit(g, font, p.gamertag, b.X(217), (y + y1 - b.Y(2)) / 2f + 0.5f, maxW, b.txt(), 0xFFFFFFFF, false, false);
            else {
                ZText.fit(g, font, p.gamertag, b.X(217), y + b.Y(11.5f), maxW, b.txt(), 0xFFFFFFFF, false, false);
                ZText.fit(g, font, sub, b.X(217), y + b.Y(21.4f), maxW, ZText.crisp(0.75f * b.uy()), 0xFFB1B2B5, false, false);
            }
        }
        boolean remove = p.following;
        String label = p.friend() ? L.t("Delete") : remove ? L.t("Cancel") : L.t("Add");
        boolean hov = b.over(xb, y, x1, y1);
        if (y1 >= b.clipTop && y <= b.clipBottom) {
            b.elevated(g, xb, y, x1, y1, ZB.DARK, hov);
            int cx = (xb + x1) / 2, isz = b.Y(11), iy = y + b.Y(5.5f);
            if (remove) ZFriends.drawCross(g, cx, iy + isz / 2, b.Y(7));
            else if (!ZFriends.icon(g, "IconAddPlayerWhite", cx - isz / 2, iy, isz, isz)) ZText.draw(g, font, "+", cx, iy + isz / 2f, b.big(), 0xFFFFFFFF, true, true);
            ZText.draw(g, font, label, cx, y + b.Y(23), ZText.crisp((remove ? 0.62f : 0.72f) * b.uy()), 0xFFFFFFFF, true, false);
        }
        b.hit(xb, y, x1, y1, () -> {
            boolean add = !p.following;
            XboxLive.setFriend(p, add);
            p.following = add;
            toast(add ? L.t("Request sent to ") + p.gamertag : (p.followsMe ? L.t("You removed ") : L.t("You cancelled the request to ")) + p.gamertag);
        });
        return y1 + b.Y(1.6f);
    }

   // ================= input =================

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        ZSel.clear();   // a click lets go of a Ctrl+A selection
        if (bar != null && e.x() >= bar[0] && e.x() < bar[2] && e.y() >= bar[1] && e.y() < bar[3]) { dragging = true; dragTo(e.y()); return true; }
        boolean wasFocus = focus;
        b.click(e.x(), e.y());
        boolean inField = e.x() >= b.X(190.9f) && e.x() < b.X(465.9f) && e.y() >= b.Y(50) && e.y() < b.Y(74.2f);
        if (wasFocus && !inField) setFocus(false);
        return true;
    }

   private void dragTo(double y) {
        if (bar == null || maxScroll <= 0) return;
        float track = bar[3] - bar[1] - bar[4];
        scroll = Math.max(0, Math.min(maxScroll, (float) ((y - bar[1] - bar[4] / 2.0) / Math.max(1, track) * maxScroll)));
    }

   @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (dragging) dragTo(e.y()); return true; }

   @Override public boolean mouseReleased(MouseButtonEvent e) { dragging = false; return true; }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (float) v * b.Y(18)));
        return true;
    }

   private void submit() {
        String q = query.toString().trim();
        setFocus(false);
        scroll = 0;
        if (q.isEmpty()) { showResults = false; XboxLive.results = null; return; }
        showResults = true;
        XboxLive.results = null;
        XboxLive.search(q);
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (focus) {
            if (ZSel.key(e, this, () -> query.toString(), v -> { query.setLength(0); query.append(v); if (v.isEmpty()) showResults = false; })) return true;
            if (k == ZKeys.BACKSPACE) {
                if (query.length() > 0) query.setLength(query.length() - 1);
                if (query.length() == 0) showResults = false;
                return true;
            }
            if (ZKeys.enter(k)) { submit(); return true; }
            if (k == ZKeys.ESC) { setFocus(false); return true; }
            if (k == ZKeys.V && e.hasControlDown()) {
                try {
                    Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft);
                    String c = String.valueOf(kh.getClass().getMethod("getClipboard").invoke(kh)).replaceAll("[\\r\\n\\t]", "");
                    for (char ch : c.toCharArray()) type(ch);
                } catch (Throwable ignored) {}
            }
            return true;
        }
        if (nav.key(k, b.boxes, b.actions)) return true;
        if (k == ZKeys.ESC) { close(); return true; }
        return true;
    }

   private void type(int cp) { if (cp >= 32 && cp != 127 && query.length() < 20) query.appendCodePoint(cp); }

   @Override
    public boolean charTyped(CharacterEvent e) {
        if (!focus) return true;
        ZSel.typed(this, v -> query.setLength(0));
        try { type(e.codepoint()); } catch (Throwable ignored) {}
        return true;
    }
}
