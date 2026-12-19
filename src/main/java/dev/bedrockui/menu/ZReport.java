package dev.bedrockui.menu;

import java.lang.reflect.Method;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZReport extends Screen {
   static final String[] WHERE = new String[]{"Chat Message", "Player Name or Gamertag"};
   static final String[] WHY = new String[]{
      "I Want to Report a Person",
      "Hate Speech",
      "Harassment or Bullying",
      "Self-Harm or Suicide",
      "Sexually Inappropriate Behavior",
      "Threat to Harm Others",
      "Unsportsmanlike Conduct",
      "Cheating"
   };
   private final Screen parent;
   private final XboxLive.Person p;
   private final ZB b = new ZB();
   private final ZNav nav = new ZNav();
   private int where = -1;
   private int why = -1;
   private int picker = -1;
   private boolean checked;
   private boolean focus;
   private boolean sending;
   private final StringBuilder comment = new StringBuilder();
   private float scroll;
   private float maxScroll;
   private float pickScroll;
   private float pickMax;
   private String note = "";
   private long noteAt;

   public ZReport(Screen parent, XboxLive.Person p) {
        super(Component.literal(L.t("Report")));
        this.parent = parent;
        this.p = p;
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

   private void close() { textInput(false); minecraft.gui.setScreen(parent); }

   @Override public void onClose() { close(); }

   private void toast(String s) { note = s; noteAt = System.currentTimeMillis(); }

   private void textInput(boolean on) {
        try {
            for (Method m : minecraft.getClass().getMethods())
                if (m.getName().equals("onTextInputFocusChange") && m.getParameterCount() == 2) { m.invoke(minecraft, this, on); return; }
        } catch (Throwable ignored) {}
    }

   @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        super.extractRenderState(g, mouseX, mouseY, pt);
        b.begin(width, height, font, picker >= 0 ? -1 : mouseX, picker >= 0 ? -1 : mouseY);
        float ts = b.txt();
        boolean hidden = XboxLive.muted.contains(p.xuid);

        // ---- left: Ocultar contenido / Denunciar a X ----
        int lx0 = b.X(10), lx1 = b.X(160.5f);
        int r1y0 = b.Y(32), r1y1 = b.Y(65);
        panel(g, lx0, r1y0, lx1, r1y1);
        ZText.draw(g, font, L.t("Hide"), b.X(23), b.Y(44), ts, 0xFFFFFFFF, false, false);
        ZText.draw(g, font, L.t("content"), b.X(23), b.Y(54), ts, 0xFFFFFFFF, false, false);
        toggle(g, b.X(118.8f), b.Y(40), b.X(148.8f), b.Y(56), hidden);
        b.hit(lx0, r1y0, lx1, r1y1, () -> { XboxLive.setMuted(p.xuid, !hidden); toast(hidden ? L.t("Content visible") : L.t("Content hidden")); });
        if (!hidden) {
            int r2y0 = b.Y(66), r2y1 = b.Y(88);
            panel(g, lx0, r2y0, lx1, r2y1);
            ZText.fit(g, font, L.t("Report ") + p.gamertag, b.X(23), b.Y(76.8f), lx1 - b.X(28), ts, 0xFFFFFFFF, false, false);
        }

        // ---- right: the form (scrolls) ----
        int rx0 = b.X(165), rx1 = b.X(469), ry0 = b.Y(32), ry1 = b.Y(262);
        panel(g, rx0, ry0, rx1, ry1);
        g.enableScissor(rx0 + b.X(1), ry0 + b.Y(1), rx1 - b.X(1), ry1 - b.Y(1));
        b.clipTop = ry0; b.clipBottom = ry1;
        int y = ry0 - Math.round(scroll);
        int fx0 = b.X(177.8f), fx1 = b.X(456.3f), cw = fx1 - fx0;
        // 1. where
        ZText.draw(g, font, L.t("Where did you see the bad behavior?"), fx0, y + b.Y(12), ts, 0xFFFFFFFF, false, false);
        ZText.draw(g, font, L.t("Tell us where the incident happened. It will help us investigate your case."), fx0, y + b.Y(22), ts, 0xFFD0D1D4, false, false);
        dropdown(g, fx0, y + b.Y(29.8f), fx1, y + b.Y(51.3f), where < 0 ? L.t("Where did you see the bad behavior?") : L.t(WHERE[where]), () -> picker = 0);
        divider(g, rx0, rx1, y + b.Y(60));
        // 2. why
        String q2 = L.t("Why do you want to report ") + p.gamertag + "?";
        ZText.fit(g, font, q2, fx0, y + b.Y(71), cw, ts, 0xFFFFFFFF, false, false);
        int ty = y + b.Y(76);
        for (String line : ZText.wrap(font, L.t("If someone is in immediate danger, call your local emergency services. Don't wait."), cw, ts)) {
            ZText.draw(g, font, line, fx0, ty + b.Y(5), ts, 0xFFD0D1D4, false, false);
            ty += b.Y(10);
        }
        int d2 = Math.max(ty + b.Y(4.8f), y + b.Y(98.8f));
        dropdown(g, fx0, d2, fx1, d2 + b.Y(21.5f), why < 0 ? q2 : L.t(WHY[why]), () -> { picker = 1; pickScroll = 0; });
        divider(g, rx0, rx1, d2 + b.Y(29.7f));
        // 3. comment
        int cy = d2 + b.Y(29.7f);
        ZText.draw(g, font, L.t("Comment (optional)"), fx0, cy + b.Y(11.5f), ts, 0xFFFFFFFF, false, false);
        int ax0 = fx0, ax1 = b.X(457), ay0 = cy + b.Y(18.5f), ay1 = cy + b.Y(76);
        if (focus) { int o = Math.max(1, b.X(0.8f)); g.fill(ax0 - o, ay0 - o, ax1 + o, ay1 + o, 0xFFFFFFFF); }
        g.fill(ax0, ay0, ax1, ay1, 0xFF1E1E1F);
        g.fill(ax0 + b.X(0.7f), ay0 + b.Y(0.7f), ax1 - b.X(0.7f), ay1 - b.Y(0.7f), 0xFF313233);
        if (comment.length() == 0 && !focus) ZText.draw(g, font, L.t("Tell us more"), b.X(184.8f), ay0 + b.Y(13), ts, 0xFFB1B2B5, false, false);
        else {
            int ly = ay0 + b.Y(10);
            String txt = comment + (focus && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
            for (String line : ZText.wrap(font, txt, ax1 - ax0 - b.X(14), ts)) {
                if (ly > ay1 - b.Y(6)) break;
                ZSel.markText(g, this, focus, font, line, comment.toString(), b.X(184.8f), ly, ts);
                ZText.draw(g, font, line, b.X(184.8f), ly, ts, 0xFFFFFFFF, false, false);
                ly += b.Y(8);
            }
        }
        b.hit(ax0, ay0, ax1, ay1, () -> { focus = true; textInput(true); });
        int hy = ay1 + b.Y(2);
        for (String line : ZText.wrap(font, L.t("You're about to report this person. Add a comment describing what happened."), cw, ts)) {
            ZText.draw(g, font, line, fx0, hy + b.Y(6), ts, 0xFFD0D1D4, false, false);
            hy += b.Y(10);
        }
        divider(g, rx0, rx1, hy + b.Y(6));
        // 4. checkbox
        int kby = hy + b.Y(23);
        int ks = b.Y(11), kx = fx0;
        g.fill(kx, kby - ks / 2, kx + ks, kby + ks / 2, 0xFF1E1E1F);
        g.fill(kx + b.X(0.7f), kby - ks / 2 + b.Y(0.7f), kx + ks - b.X(0.7f), kby + ks / 2 - b.Y(0.7f), checked ? 0xFF3C8527 : 0xFF313233);
        if (checked) {
            int t = Math.max(1, b.X(0.7f));
            for (int i = 0; i < ks / 3; i++) g.fill(kx + ks / 4 + i, kby + i - t, kx + ks / 4 + i + t, kby + i, 0xFFFFFFFF);
            for (int i = 0; i < ks / 2; i++) g.fill(kx + ks / 4 + ks / 3 + i, kby + ks / 3 - i - t, kx + ks / 4 + ks / 3 + i + t, kby + ks / 3 - i, 0xFFFFFFFF);
        }
        ZText.fit(g, font, L.t("This information is accurate and complete to the best of my knowledge."), b.X(192), kby + 0.5f, fx1 - b.X(192), ts, 0xFFFFFFFF, false, false);
        b.hit(kx, kby - ks / 2, fx1, kby + ks / 2, () -> checked = !checked);
        divider(g, rx0, rx1, kby + b.Y(15));
        // 5. buttons
        int by = kby + b.Y(23);
        boolean ok = where >= 0 && why >= 0 && checked && !sending;
        b.button(g, b.X(175), by, b.X(453), by + b.Y(22), sending ? L.t("Sending…") : L.t("Report"), null, ok ? ZB.RED : ZB.DISABLED, false, this::send);
        b.button(g, b.X(175), by + b.Y(28), b.X(453), by + b.Y(50), L.t("Cancel"), null, ZB.LIGHT, false, this::close);
        float content = by + b.Y(56) - (ry0 - Math.round(scroll));
        b.clipTop = -1; b.clipBottom = Integer.MAX_VALUE;
        g.disableScissor();
        maxScroll = Math.max(0, content - (ry1 - ry0));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        b.scrollbar(g, b.X(463), ry0 + b.Y(4), b.X(467.5f), ry1 - b.Y(4), scroll, maxScroll, ry1 - ry0, content, false);

        b.topBar(g, L.t("REPORT BAD BEHAVIOR"), this::close, false);

        if (picker >= 0) drawPicker(g, mouseX, mouseY);
        else nav.draw(g, b.boxes, Math.max(1, height / 270));

        if (!note.isEmpty() && System.currentTimeMillis() - noteAt < 3000) {
            int w = Math.round(font.width(note) * ZText.crisp(ts)) + b.X(10);
            int x0 = width / 2 - w / 2, y0 = b.Y(244), y1 = b.Y(255.5f);
            g.fill(x0, y0, x0 + w, y1, 0xF0242526);
            ZText.draw(g, font, note, width / 2f, (y0 + y1) / 2f + 0.5f, ts, 0xFFFFFFFF, true, false);
        }
    }

   private void panel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(0.7f), y0 + b.Y(0.7f), x1 - b.X(0.7f), y1 - b.Y(0.7f), 0xFF48494A);
        g.fill(x0 + b.X(0.7f), y0 + b.Y(0.7f), x1 - b.X(0.7f), y0 + b.Y(1.4f), 0xFF5A5B5C);
    }

   private void divider(GuiGraphicsExtractor g, int x0, int x1, int y) {
        g.fill(x0 + b.X(0.7f), y, x1 - b.X(0.7f), y + b.Y(0.7f), 0xFF3A3B3C);
        g.fill(x0 + b.X(0.7f), y + b.Y(0.7f), x1 - b.X(0.7f), y + b.Y(1.4f), 0xFF5A5B5C);
    }

   /** Bedrock on/off switch: off = light knob left + dark "O" half; on = green "I" half + light knob right. */
    private void toggle(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, boolean on) {
        ZToggle.draw(g, x0, y0, x1, y1, on, false);
    }

   private void dropdown(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, String label, Runnable r) {
        b.elevated(g, x0, y0, x1, y1, ZB.LIGHT, b.over(x0, y0, x1, y1) && y0 >= b.clipTop);
        ZText.fit(g, font, label, b.X(186.8f), b.midY(y0, y1), x1 - b.X(200), b.txt(), 0xFF1E1E1F, false, false);
        ZGroup.drawChevron(g, b.X(442), Math.round(b.midY(y0, y1)), b.X(7), b.Y(4), 0xFF1E1E1F);
        b.hit(x0, y0, x1, y1, r);
    }

   private void drawPicker(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        b.begin(width, height, font, mouseX, mouseY);
        b.noBar = true;
        g.fill(0, 0, width, height, 0xB0000000);
        String[] opts = picker == 0 ? WHERE : WHY;
        int sel = picker == 0 ? where : why;
        String title = picker == 0 ? L.t("Where did you see the bad behavior?") : L.t("Why do you want to report ") + p.gamertag + "?";
        int x0 = b.X(122), x1 = b.X(358);
        int rowH = b.Y(24);
        int y0, hy, ly1;
        if (picker == 0) { y0 = b.Y(98); hy = b.Y(122); ly1 = hy + opts.length * rowH + b.Y(1); }
        else { y0 = b.Y(21.5f); hy = b.Y(45.5f); ly1 = b.Y(248.8f); }
        g.fill(x0, y0, x1, ly1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), hy, 0xFF48494A);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), y0 + b.Y(2), 0xFF5A5B5C);
        ZText.fit(g, font, title, (x0 + x1) / 2f - b.X(6), (y0 + hy) / 2f + 0.5f, x1 - x0 - b.X(40), b.txt(), 0xFFFFFFFF, true, false);
        ZFriends.drawCross(g, b.X(346), (y0 + hy) / 2, b.Y(7));
        b.hit(b.X(337), y0, x1, hy, () -> picker = -1);
        int listTop = hy + b.Y(1), listBot = ly1 - b.Y(1);
        int total = opts.length * rowH;
        pickMax = Math.max(0, total - (listBot - listTop));
        pickScroll = Math.max(0, Math.min(pickScroll, pickMax));
        g.enableScissor(x0, listTop, x1, listBot);
        b.clipTop = listTop; b.clipBottom = listBot;
        int rx1 = pickMax > 0 ? b.X(350) : x1 - b.X(1);
        int y = listTop - Math.round(pickScroll);
        for (int i = 0; i < opts.length; i++) {
            int ry0 = y, ry1 = y + rowH - b.Y(1);
            boolean hov = b.over(x0, Math.max(ry0, listTop), rx1, Math.min(ry1, listBot));
            g.fill(x0 + b.X(1), ry0, rx1, ry1, hov ? 0xFF6D6D6E : 0xFF5A5B5C);
            if (i == sel) {
                int o = Math.max(1, b.X(0.8f));
                g.fill(x0 + b.X(1), ry0, rx1, ry0 + o, 0xFFFFFFFF); g.fill(x0 + b.X(1), ry1 - o, rx1, ry1, 0xFFFFFFFF);
                g.fill(x0 + b.X(1), ry0, x0 + b.X(1) + o, ry1, 0xFFFFFFFF); g.fill(rx1 - o, ry0, rx1, ry1, 0xFFFFFFFF);
                int cw = b.X(8), ch = b.Y(6), ccx = rx1 - b.X(12), ccy = (ry0 + ry1) / 2;
                if (!ZFriends.icon(g, "checkmark@0.5x.icon", ccx - cw / 2, ccy - ch / 2, cw, ch)) ZText.draw(g, font, "✓", ccx, ccy, b.txt(), 0xFFFFFFFF, true, false);
            }
            ZText.draw(g, font, L.t(opts[i]), b.X(130.6f), (ry0 + ry1) / 2f + 0.5f, b.txt(), 0xFFFFFFFF, false, false);
            final int k = i;
            b.hit(x0, ry0, rx1, ry1, () -> { if (picker == 0) where = k; else why = k; picker = -1; });
            y += rowH;
        }
        b.clipTop = -1; b.clipBottom = Integer.MAX_VALUE;
        g.disableScissor();
        if (pickMax > 0) b.scrollbar(g, b.X(351.5f), listTop + b.Y(3), b.X(356), listBot - b.Y(3), pickScroll, pickMax, listBot - listTop, total, false);
    }

   private void send() {
      if (this.where >= 0 && this.why >= 0 && this.checked && !this.sending) {
         this.sending = true;
         String s = this.why == 6 ? "FairplayUnsporting" : (this.why == 7 ? "FairPlayCheater" : (this.where == 0 ? "CommsTextMessage" : "UserContentGamertag"));
         String s1 = WHY[this.why] + (this.comment.length() > 0 ? ": " + this.comment : "");
         XboxLive.report(this.p, s, s1, var1x -> {
            this.sending = false;
            if (var1x) {
               this.toast(L.t("Thanks. We'll review your report."));
               this.minecraft.execute(this::close);
            } else {
               this.toast(L.t("Couldn't send the report. Please try again."));
            }
         });
      }
   }

   // ---------------- input ----------------

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        ZSel.clear();   // a click lets go of a Ctrl+A selection
        boolean was = focus;
        boolean hit = b.click(e.x(), e.y());
        if (!hit && picker >= 0) picker = -1;
        if (was && focus && hit && !insideComment(e.x(), e.y())) { focus = false; textInput(false); }
        else if (was && !hit) { focus = false; textInput(false); }
        return true;
    }

   private boolean insideComment(double x, double y) { return x >= b.X(177.8f) && x < b.X(457) && focus; }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        if (picker >= 0) pickScroll = Math.max(0, Math.min(pickMax, pickScroll - (float) v * b.Y(18)));
        else scroll = Math.max(0, Math.min(maxScroll, scroll - (float) v * b.Y(18)));
        return true;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (picker >= 0) { if (k == ZKeys.ESC) picker = -1; else nav.key(k, b.boxes, b.actions); return true; }
        if (focus) {
            if (ZSel.key(e, this, () -> comment.toString(), v -> { comment.setLength(0); comment.append(v); })) return true;
            if (k == ZKeys.BACKSPACE) { if (comment.length() > 0) comment.setLength(comment.length() - 1); return true; }
            if (k == ZKeys.ESC) { focus = false; textInput(false); return true; }
            if (k == ZKeys.V && e.hasControlDown()) {
                try {
                    Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft);
                    for (char c : String.valueOf(kh.getClass().getMethod("getClipboard").invoke(kh)).toCharArray()) if (c >= 32 && comment.length() < 500) comment.append(c);
                } catch (Throwable ignored) {}
            }
            return true;
        }
        if (nav.key(k, b.boxes, b.actions)) return true;
        if (k == ZKeys.ESC) { close(); return true; }
        return true;
    }

   @Override
    public boolean charTyped(CharacterEvent e) {
        if (!focus) return true;
        ZSel.typed(this, v -> comment.setLength(0));
        try { int cp = e.codepoint(); if (cp >= 32 && cp != 127 && comment.length() < 500) comment.appendCodePoint(cp); } catch (Throwable ignored) {}
        return true;
    }
}
