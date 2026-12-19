package dev.bedrockui.menu;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZGroup extends Screen {
   static boolean active;
   static boolean open;
   static final int MAX = 15;
   static final List<String[]> chat = new ArrayList<>();
   static boolean chatVisible = true;
   private final Screen parent;
   private final ZB b = new ZB();
   private final ZNav nav = new ZNav();
   private boolean picker;
   private String note = "";
   private long noteAt;

   static void create() { active = true; chat.clear(); chat.add(new String[] { null, L.t("You created the party") }); }

   static void leave() { active = false; open = false; chat.clear(); }

   static String tag() { return (open ? L.t("Open Party") : L.t("Invite-Only Party")) + " (1/" + MAX + ")"; }

   public ZGroup(Screen parent) {
        super(Component.literal(L.t("Create Party")));
        this.parent = parent;
        if (!active) { create(); toast(L.t("You joined a party")); }
    }

   @Override public boolean isPauseScreen() { return parent == null || parent.isPauseScreen(); }

   Screen parentScreen() { return parent; }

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

   @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        super.extractRenderState(g, mouseX, mouseY, pt);
        b.begin(width, height, font, picker ? -1 : mouseX, picker ? -1 : mouseY);
        float ts = b.txt();

        // ---- left: AJUSTES DEL GRUPO ----
        int lx0 = b.X(10.9f), lx1 = b.X(159.9f), ly0 = b.Y(32.6f), ly1 = b.Y(150);
        g.fill(lx0, ly0, lx1, ly1, 0xFF1E1E1F);
        g.fill(lx0 + b.X(1), ly0 + b.Y(1), lx1 - b.X(1), ly1 - b.Y(1), 0xFF48494A);
        g.fill(lx0 + b.X(1), ly0 + b.Y(1), lx1 - b.X(1), ly0 + b.Y(2), 0xFF5A5B5C);
        ZText.draw(g, font, L.t("PARTY SETTINGS"), b.X(23), b.Y(50), ts, 0xFFFFFFFF, false, true);
        int y = b.Y(56.7f);
        for (String line : ZText.wrap(font, L.t("A party can have up to ") + MAX + L.t(" players."), b.X(124), ts)) {
            ZText.draw(g, font, line, b.X(23), y + b.Y(5), ts, 0xFFD0D1D4, false, false);
            y += b.Y(9.9f);
        }
        g.fill(lx0 + b.X(1), b.Y(79), lx1 - b.X(1), b.Y(79.6f), 0xFF5A5B5C);
        g.fill(lx0 + b.X(1), b.Y(79.6f), lx1 - b.X(1), b.Y(80.2f), 0xFF3A3B3C);
        ZText.draw(g, font, L.t("Party Privacy"), b.X(23), b.Y(90), ts, 0xFFFFFFFF, false, false);
        int dx0 = b.X(23.4f), dx1 = b.X(147), dy0 = b.Y(97.6f), dy1 = b.Y(121.3f);
        b.elevated(g, dx0, dy0, dx1, dy1, ZB.LIGHT, b.over(dx0, dy0, dx1, dy1));
        ZText.draw(g, font, open ? L.t("Open") : L.t("Invite Only"), b.X(32), b.midY(dy0, dy1), ts, 0xFF1E1E1F, false, false);
        int cw = b.X(7), ch = b.Y(4), cx = b.X(132.5f), cy = Math.round(b.midY(dy0, dy1));
        drawChevron(g, cx, cy, cw, ch, 0xFF1E1E1F);
        b.hit(dx0, dy0, dx1, dy1, () -> picker = true);
        y = b.Y(124);
        String desc = open ? L.t("Any of your friends can join the party.") : L.t("Players need an invite to join the party.");
        for (String line : ZText.wrap(font, desc, b.X(124), ts)) {
            ZText.draw(g, font, line, b.X(23), y + b.Y(5), ts, 0xFFD0D1D4, false, false);
            y += b.Y(9.9f);
        }

        // ---- right: people to invite ----
        int rx0 = b.X(165.5f), rx1 = b.X(469.5f), ry0 = b.Y(32.6f);
        List<XboxLive.Person> fr = XboxLive.friends;
        int rcx = (rx0 + rx1) / 2;
        if (fr.isEmpty()) {
            int ry1 = b.Y(146);
            panel(g, rx0, ry0, rx1, ry1);
            ZText.draw(g, font, L.t("No people found"), rcx, b.Y(45.8f), ts, 0xFFFFFFFF, true, false);
            ZFriends.art(g, b, "invites_empty-27f", rcx, b.Y(81.4f), 56.7f);
            int ty = b.Y(89.3f);
            for (String line : ZText.wrap(font, L.t("Add friends or play games to find people to party up with."), b.X(284), ts)) {
                ZText.draw(g, font, line, rcx, ty + b.Y(5), ts, 0xFFD0D1D4, true, false);
                ty += b.Y(9.9f);
            }
            int bx0 = b.X(238), bx1 = b.X(396.6f), by0 = b.Y(114.4f), by1 = b.Y(135.8f);
            b.elevated(g, bx0, by0, bx1, by1, ZB.LIGHT, b.over(bx0, by0, bx1, by1));
            float isz = b.Y(11), tw = font.width(L.t("Find People")) * ZText.crisp(ts), sx = (bx0 + bx1) / 2f - (isz + b.X(4) + tw) / 2f, my = b.midY(by0, by1);
            ZFriends.drawSearchGlyph(g, Math.round(sx), Math.round(my - isz / 2), Math.round(isz), 0xFF1E1E1F);
            ZText.draw(g, font, L.t("Find People"), sx + isz + b.X(4), my, ts, 0xFF1E1E1F, false, false);
            b.hit(bx0, by0, bx1, by1, () -> minecraft.gui.setScreen(new ZPeople(this, true)));
        } else {
            int rows = Math.min(fr.size(), 5);
            int ry1 = ry0 + b.Y(24) + rows * b.Y(36) + b.Y(6);
            panel(g, rx0, ry0, rx1, ry1);
            ZText.draw(g, font, L.t("Invite Friends"), b.X(173), b.Y(45.8f), ts, 0xFFFFFFFF, false, true);
            int yy = b.Y(56);
            for (int i = 0; i < rows; i++) {
                XboxLive.Person p = fr.get(i);
                int x0 = b.X(171), xm = b.X(429), x1 = b.X(463.5f), y1 = yy + b.Y(34);
                b.elevated(g, x0, yy, xm, y1, ZB.DARK, false);
                int as = b.Y(25), ax = x0 + b.X(4.5f), ay = yy + b.Y(4);
                if (!ZFriends.avatar(g, p.pic, ax, ay, as)) ZFriends.greyHead(g, ax, ay, as);
                ZText.fit(g, font, p.gamertag, ax + as + b.X(5), yy + b.Y(11.5f), xm - ax - as - b.X(10), ts, 0xFFFFFFFF, false, false);
                ZText.fit(g, font, p.presenceText, ax + as + b.X(5), yy + b.Y(21.4f), xm - ax - as - b.X(10), ZText.crisp(0.72f * b.uy()), 0xFFB1B2B5, false, false);
                boolean hov = b.over(xm + b.X(1), yy, x1, y1);
                b.elevated(g, xm + b.X(1), yy, x1, y1, ZB.DARK, hov);
                int icx = (xm + x1) / 2, isz = b.Y(11);
                if (!ZFriends.icon(g, "IconPartyInviteWhite", icx - isz / 2, yy + b.Y(5.5f), isz, isz)) ZText.draw(g, font, "+", icx, yy + b.Y(11), b.big(), 0xFFFFFFFF, true, true);
                ZText.draw(g, font, L.t("Invite"), icx, yy + b.Y(23), ZText.crisp(0.7f * b.uy()), 0xFFFFFFFF, true, false);
                b.hit(xm + b.X(1), yy, x1, y1, () -> toast(L.t("Xbox party invites can't be sent from Java Edition yet")));
                yy = y1 + b.Y(2);
            }
        }

        b.topBar(g, L.t("CREATE PARTY"), this::close, false);

        if (picker) drawPicker(g, mouseX, mouseY);
        else nav.draw(g, b.boxes, Math.max(1, height / 270));

        if (!note.isEmpty() && System.currentTimeMillis() - noteAt < 3500) {
            int w = Math.round(font.width(note) * ZText.crisp(ts)) + b.X(8);
            int x0 = width / 2 - w / 2, y0 = b.Y(244), y1 = b.Y(255.5f);
            g.fill(x0, y0, x0 + w, y1, 0xF0242526);
            ZText.draw(g, font, note, width / 2f, (y0 + y1) / 2f + 0.5f, ts, 0xFFFFFFFF, true, false);
        }
    }

   private void panel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), y1 - b.Y(1), 0xFF313233);
    }

   static void drawChevron(GuiGraphicsExtractor g, int cx, int cy, int w, int h, int col) {
        int t = Math.max(1, w / 7);
        for (int i = 0; i <= w / 2; i++) {
            int yy = cy - h / 2 + i * h / Math.max(1, w / 2);
            g.fill(cx - w / 2 + i, yy, cx - w / 2 + i + t, yy + t, col);
            g.fill(cx + w / 2 - i - t, yy, cx + w / 2 - i, yy + t, col);
        }
    }

   private static void darkSearch(GuiGraphicsExtractor g, int x, int y, int s) {
        int t = Math.max(1, s / 10), r = s * 3 / 8, cx = x + r + t, cy = y + r + t, c = 0xFF1E1E1F;
        g.fill(cx - r, cy - r, cx + r, cy - r + t, c);
        g.fill(cx - r, cy + r - t, cx + r, cy + r, c);
        g.fill(cx - r, cy - r, cx - r + t, cy + r, c);
        g.fill(cx + r - t, cy - r, cx + r, cy + r, c);
        for (int i = 0; i < s / 3; i++) g.fill(cx + r - t + i, cy + r - t + i, cx + r + i + t, cy + r + i + t, c);
    }

   /** "Group privacy" picker: Open / Invite only with a check on the current one. */
    private void drawPicker(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        b.begin(width, height, font, mouseX, mouseY);
        b.noBar = true;
        g.fill(0, 0, width, height, 0xB0000000);
        int x0 = b.X(122), x1 = b.X(357.7f), y0 = b.Y(98.6f), y1 = b.Y(171.8f);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), b.Y(122), 0xFF48494A);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), y0 + b.Y(2), 0xFF5A5B5C);
        ZText.draw(g, font, L.t("Party Privacy"), (x0 + x1) / 2f, b.Y(110.3f), b.txt(), 0xFFFFFFFF, true, false);
        int xx0 = b.X(340.6f), xx1 = b.X(351.4f);
        ZFriends.drawCross(g, (xx0 + xx1) / 2, b.Y(110.3f), b.Y(7));
        b.hit(b.X(335), y0, x1, b.Y(122), () -> picker = false);
        option(g, x0, x1, b.Y(123.6f), b.Y(147), L.t("Open"), open, () -> { open = true; picker = false; });
        option(g, x0, x1, b.Y(148.7f), b.Y(170.8f), L.t("Invite Only"), !open, () -> { open = false; picker = false; });
    }

   private void option(GuiGraphicsExtractor g, int x0, int x1, int y0, int y1, String label, boolean sel, Runnable r) {
        boolean hov = b.over(x0, y0, x1, y1);
        g.fill(x0 + b.X(1), y0, x1 - b.X(1), y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(2), y0 + b.Y(1), x1 - b.X(2), y1 - b.Y(1), hov ? 0xFF6D6D6E : 0xFF5A5B5C);
        if (sel) {
            int o = Math.max(1, b.X(1));
            g.fill(x0 + b.X(1), y0, x1 - b.X(1), y0 + o, 0xFFFFFFFF);
            g.fill(x0 + b.X(1), y1 - o, x1 - b.X(1), y1, 0xFFFFFFFF);
            g.fill(x0 + b.X(1), y0, x0 + b.X(1) + o, y1, 0xFFFFFFFF);
            g.fill(x1 - b.X(1) - o, y0, x1 - b.X(1), y1, 0xFFFFFFFF);
            int cw = b.X(8), ch = b.Y(6), cx = b.X(345), cy = (y0 + y1) / 2;
            if (!ZFriends.icon(g, "checkmark@0.5x.icon", cx - cw / 2, cy - ch / 2, cw, ch)) ZText.draw(g, font, "✓", cx, cy, b.txt(), 0xFFFFFFFF, true, false);
        }
        ZText.draw(g, font, label, b.X(130.6f), (y0 + y1) / 2f + 0.5f, b.txt(), 0xFFFFFFFF, false, false);
        b.hit(x0, y0, x1, y1, r);
    }

   @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (!b.click(e.x(), e.y()) && picker) picker = false;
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
}
