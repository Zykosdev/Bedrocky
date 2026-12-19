package dev.bedrockui.menu;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Desktop;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ZFriends extends Screen {
   private final Screen parent;
   private final ZB b = new ZB();
   private final ZNav nav = new ZNav();
   private final StringBuilder query = new StringBuilder();
   private boolean searchFocus;
   private boolean party;
   private float scroll;
   private float maxScroll;
   private long openedAt = System.currentTimeMillis();
   private XboxLive.Person detail;
   private boolean selfDetail;
   private String note = "";
   private long noteAt;
   private long closingAt;
   private boolean leaving;
   static final float OPEN_MS = 320.0F;
   static final float CLOSE_MS = 260.0F;
   private boolean confirmLeave;
   private boolean chatFocus;
   private final StringBuilder chatText = new StringBuilder();
   private static Object selfLookup;
   private static boolean selfTried;
   private static Method faceMethod;
   private static final Map<String, Object> assets = new ConcurrentHashMap<>();
   private static final Map<String, Object> avatars = new ConcurrentHashMap<>();
   private static final ExecutorService loader = Executors.newFixedThreadPool(2, var0 -> {
      Thread thread = new Thread(var0, "ANS Social images");
      thread.setDaemon(true);
      return thread;
   });
   static int texSeq;
   private static File assetDir;
   private static boolean dirTried;

   public static void open() {
        Minecraft mc = Minecraft.getInstance();
        Screen cur = mc.gui == null ? null : mc.gui.screen();
        if (cur instanceof ZFriends) return;
        ZSound.click();
        ZSound.chestOpen();
        mc.gui.setScreen(new ZFriends(cur));
    }

   public ZFriends(Screen parent) {
        super(Component.literal(L.t("Social")));
        this.parent = parent;
        XboxLive.wake();
    }

   @Override public boolean isPauseScreen() { return parent == null || parent.isPauseScreen(); }

   Screen parentScreen() { return parent; }

   @Override
    protected void init() {
        try { if (parent != null && (parent.width != width || parent.height != height)) parent.init(width, height); } catch (Throwable ignored) {}
    }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      try {
         ZPlay.clearLwpDirt();
         if (this.parent != null) {
            this.parent.extractBackground(var1, -1, -1, var4);
         } else if (!NoBlur.bg(this, var1, var4)) {
            super.extractBackground(var1, var2, var3, var4);
         }
      } catch (Throwable throwable1) {
         try {
            super.extractBackground(var1, var2, var3, var4);
         } catch (Throwable throwable) {
         }
      }
   }

   private void close() {
      TogHover.friendsClose(this, false);
      if (this.closingAt == 0L) {
         this.closingAt = System.currentTimeMillis();
      }
   }

   @Override public void onClose() { close(); }

   private void textInput(boolean on) {
        try {
            for (Method m : minecraft.getClass().getMethods())
                if (m.getName().equals("onTextInputFocusChange") && m.getParameterCount() == 2) { m.invoke(minecraft, this, on); return; }
        } catch (Throwable ignored) {}
    }

   private void focusSearch(boolean on) { searchFocus = on; textInput(on); }

   private void openProfile(XboxLive.Person p) {
        if (XboxLive.state != XboxLive.State.READY) { toast(L.t("Sign in to Xbox first")); return; }
        textInput(false);
        minecraft.gui.setScreen(new ZProfile(this, p));
    }

   private void openPeople() {
        if (XboxLive.state != XboxLive.State.READY) { toast(L.t("Sign in first to find people")); return; }
        textInput(false);
        minecraft.gui.setScreen(new ZPeople(this, true));
    }

   private void toast(String s) { note = s; noteAt = System.currentTimeMillis(); }

   @Override
   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (this.parent != null) {
         try {
            this.parent.extractRenderState(var1, -1, -1, var4);
         } catch (Throwable throwable) {
            var1.fill(0, 0, this.width, this.height, -14671840);
         }
      }

      float f;
      if (this.closingAt != 0L) {
         float f1 = Math.min(1.0F, (float)(System.currentTimeMillis() - this.closingAt) / 260.0F);
         if (f1 >= 1.0F) {
            if (!this.leaving) {
               this.leaving = true;
               this.minecraft.execute(() -> {
                  if (this.minecraft.gui.screen() == this) {
                     this.minecraft.gui.setScreen(this.parent);
                  }
               });
            }

            return;
         }

         f = 1.0F - f1 * f1 * f1;
      } else {
         float f4 = Math.min(1.0F, (float)(System.currentTimeMillis() - this.openedAt) / 320.0F);
         float f2 = 1.0F - f4;
         f = 1.0F - f2 * f2 * f2;
      }

      var1.fill(0, 0, this.width, this.height, Math.round(102.0F * f) << 24);
      boolean flag = this.detail != null || this.selfDetail || this.confirmLeave;
      String s = XboxLive.takeFriendError();
      if (s != null) {
         this.toast(s);
      }

      this.b.begin(this.width, this.height, this.font, flag ? -1 : var2, flag ? -1 : var3);
      this.b.noBar = true;
      this.b.clipTop = -1;
      this.b.clipBottom = Integer.MAX_VALUE;
      if (ZGroup.active) {
         this.drawChat(var1);
      }

      int j1 = Math.round((1.0F - f) * this.b.X(188.0F));
      var1.pose().pushMatrix();
      var1.pose().translate(j1, 0.0F);
      this.drawDrawer(var1);
      var1.pose().popMatrix();
      if (this.confirmLeave) {
         this.drawLeave(var1, var2, var3);
      } else if (flag) {
         this.drawDetail(var1, var2, var3);
      } else {
         this.nav.draw(var1, this.b.boxes, Math.max(1, this.height / 270));
      }

      if (!this.note.isEmpty() && System.currentTimeMillis() - this.noteAt < 3500L) {
         float f3 = this.b.txt();
         int i = Math.round(this.font.width(this.note) * ZText.crisp(f3)) + this.b.X(12.0F);
         int j = this.b.X(286.0F);
         int k = j - i;
         int l = this.b.Y(240.0F);
         int i1 = this.b.Y(258.0F);
         var1.fill(k, l, j, i1, -14803425);
         var1.fill(k + this.b.X(1.0F), l + this.b.Y(1.0F), j - this.b.X(1.0F), i1 - this.b.Y(1.0F), -13553101);
         ZText.draw(var1, this.font, this.note, (k + j) / 2.0F, (l + i1) / 2.0F + 0.5F, f3, -1, true, false);
      }
   }

   private void drawDrawer(GuiGraphicsExtractor g) {
        int W = width, H = height;
        int dx0 = b.X(292);
        // drawer: 1u black outline, neutral face
        g.fill(dx0, 0, W, H, 0xFF1E1E1F);
        g.fill(dx0 + b.X(1), b.Y(1), W - b.X(1), H - b.Y(1), 0xFF48494A);

        // search field
        int sx0 = b.X(297.4f), sx1 = b.X(446.7f), sy0 = b.Y(5.3f), sy1 = b.Y(28.4f);
        g.fill(sx0, sy0, sx1, sy1, searchFocus ? 0xFFFFFFFF : 0xFF1E1E1F);
        g.fill(sx0 + b.X(1), sy0 + b.Y(1), sx1 - b.X(1), sy1 - b.Y(1), 0xFF313233);
        g.fill(sx0 + b.X(1), sy0 + b.Y(1), sx1 - b.X(1), sy0 + b.Y(3), 0xFF2A2B2C);
        int isz = b.Y(12);
        drawSearchGlyph(g, b.X(303.5f), (sy0 + sy1) / 2 - isz / 2, isz);
        boolean ph = query.length() == 0 && !searchFocus;
        String shown = ph ? L.t("Find People") : query + (searchFocus && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        float ts = b.txt();
        while (font.width(shown) * ZText.crisp(ts) > sx1 - b.X(320) - b.X(6) && shown.length() > 1) shown = shown.substring(1);
        ZSel.markText(g, this, searchFocus, font, shown, query.toString(), b.X(319.8f), (sy0 + sy1) / 2f + 0.5f, ts);
        ZText.draw(g, font, shown, b.X(319.8f), (sy0 + sy1) / 2f + 0.5f, ts, ph ? 0xFFB1B2B5 : 0xFFFFFFFF, false, false);
        b.hit(sx0, sy0, sx1, sy1, this::openPeople);

        // close
        int cx0 = b.X(451.3f), cx1 = b.X(474.7f);
        b.elevated(g, cx0, sy0, cx1, sy1, ZB.DARK, b.over(cx0, sy0, cx1, sy1));
        int cs = b.Y(9.5f), ccx = (cx0 + cx1) / 2, ccy = (sy0 + sy1 - b.Y(2)) / 2;
        if (!icon(g, "crossWhite", ccx - cs / 2, ccy - cs / 2, cs, cs)) drawCross(g, ccx, ccy, cs);
        b.hit(cx0, sy0, cx1, sy1, this::close);

        // inner frame: tabs + header + list
        int px0 = b.X(297.4f), px1 = b.X(474.7f), py0 = b.Y(33), py1 = H - b.Y(5.3f);
        g.fill(px0, py0, px1, py1, 0xFF1E1E1F);
        g.fill(px0 + b.X(1), py0 + b.Y(1), px1 - b.X(1), py1 - b.Y(1), 0xFF313233);
        int mid = b.X(386);
        tab(g, px0, mid, false);
        tab(g, mid, px1, true);
        int ky0 = b.Y(39.6f), ky1 = b.Y(49.5f);
        b.keycap(g, b.X(292.8f), ky0, b.X(303.4f), ky1, false);
        b.keycap(g, b.X(468.6f), ky0, b.X(479.2f), ky1, true);

        // header strip
        int hy0 = b.Y(56), hy1 = b.Y(72.8f);
        boolean inGroup = party && ZGroup.active;
        if (!inGroup) {
            g.fill(px0 + b.X(1), hy0, px1 - b.X(1), hy1, 0xFF1E1E1F);
            ZText.draw(g, font, party ? L.t("PARTY") : L.t("PEOPLE"), (px0 + px1) / 2f, (hy0 + hy1) / 2f + 0.5f, b.big(), 0xFFFFFFFF, true, true);
        }

        // list body
        int ly0 = inGroup ? hy0 : hy1, ly1 = py1 - b.Y(1);
        g.enableScissor(px0 + b.X(1), ly0, px1 - b.X(1), ly1);
        b.clipTop = ly0; b.clipBottom = ly1;
        float content = party ? drawParty(g, ly0) : drawPeople(g, ly0);
        b.clipTop = -1; b.clipBottom = Integer.MAX_VALUE;
        g.disableScissor();
        maxScroll = Math.max(0, content - (ly1 - ly0));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        if (maxScroll > 0) {
            float view = ly1 - ly0;
            int track = ly1 - ly0 - b.Y(4), thumb = Math.max(b.Y(16), Math.round(track * view / content));
            int pos = ly0 + b.Y(2) + Math.round((track - thumb) * (scroll / maxScroll));
            g.fill(px1 - b.X(4), pos, px1 - b.X(2), pos + thumb, 0xFFB1B2B5);
        }
    }

   private boolean searching() { return !party && XboxLive.results != null && query.length() > 0; }

   private void tab(GuiGraphicsExtractor g, int x0, int x1, boolean partyTab) {
        boolean sel = party == partyTab;
        int bx = Math.max(1, b.X(1)), bb = Math.max(1, b.Y(1));
        int y0 = b.Y(sel ? 34.5f : 33), y1 = b.Y(56);
        boolean hov = !sel && b.over(x0, b.Y(33), x1, y1);
        if (sel) {
            g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
            g.fill(x0 + bx, y0 + bb, x1 - bx, y1, 0xFF313233);
        } else {
            g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
            int sh0 = b.Y(53.5f);
            g.fill(x0 + bx, sh0, x1 - bx, y1 - bb, 0xFF313233);
            g.fill(x0 + bx, y0 + bb, x1 - bx, sh0, hov ? 0xFF5A5B5C : 0xFF48494A);
            g.fill(x0 + bx, y0 + bb, x1 - bx, y0 + 2 * bb, 0xFF6D6D6E);
            g.fill(x0 + bx, y0 + bb, x0 + 2 * bx, sh0, 0xFF6D6D6E);
            g.fill(x1 - 2 * bx, y0 + 2 * bb, x1 - bx, sh0, 0xFF5A5B5C);
        }
        int isz = b.Y(12), cx = (x0 + x1) / 2, cy = sel ? b.Y(45.5f) : b.Y(43.5f);
        String asset = partyTab ? "party@0.5x.icon" : "people-tab@0.5x.icon";
        if (partyTab && ZGroup.active) groupIcon(g, cx - isz / 2, cy - isz / 2, isz);
        else if (!icon(g, asset, cx - isz / 2, cy - isz / 2, isz, isz))
            ZPlay.drawIcon(g, ZPlay.IC_SOCIAL, new int[] { 0xFFFFFFFF, 0xFF313233 }, cx - isz / 2f, cy - isz / 2f, isz);
        if (sel) { int uw = b.X(24); g.fill(cx - uw / 2, b.Y(54.5f), cx + uw / 2, b.Y(55.5f), 0xFFFFFFFF); }
        else b.hit(x0, b.Y(33), x1, y1, () -> switchTab(partyTab));
    }

   private void switchTab(boolean toParty) { party = toParty; scroll = 0; }

   /** GENTE tab. Returns content height. */
    private float drawPeople(GuiGraphicsExtractor g, int top) {
        int y = top - Math.round(scroll);
        int cx = b.X(385.7f);
        float ts = b.txt();
        XboxLive.State st = XboxLive.state;
        if (st == XboxLive.State.READY) {
            y += b.Y(4.5f);
            String status = L.t("Playing Minecraft");
            row(g, y, XboxLive.myGamertag + L.t(" (You)"), status, null, true, true, () -> openProfile(null));
            y += b.Y(34.7f);
            List<XboxLive.Person> fr = XboxLive.friends;
            if (fr.isEmpty()) {
                if (XboxLive.loadingFriends || XboxLive.friendsAt == 0) {
                    ZText.draw(g, font, L.t("Loading friends…"), cx, y + b.Y(23), ts, 0xFFFFFFFF, true, false);
                    return y + b.Y(40) - top + scroll;
                }
                ZText.draw(g, font, L.t("Let's add some friends!"), cx, y + b.Y(23), ts, 0xFFFFFFFF, true, false);
                art(g, "People_Empty", cx, y + b.Y(80.5f));
                int by0 = y + b.Y(89.8f), by1 = y + b.Y(112);
                b.button(g, b.X(336.3f), by0, b.X(435.9f), by1, L.t("Find People"), null, ZB.GREEN, false, this::openPeople);
                return by1 + b.Y(8) - top + scroll;
            }
            int online = 0;
            for (XboxLive.Person p : fr) if (p.online) online++;
            y += b.Y(3);
            y = section(g, y, L.t("Online (") + online + ")");
            for (XboxLive.Person p : fr) {
                if (!p.online) continue;
                row(g, y, p.gamertag, p.presenceText, p.pic, true, false, () -> openProfile(p));
                y += b.Y(36.2f);
            }
            if (online < fr.size()) {
                y = section(g, y, L.t("Offline (") + (fr.size() - online) + ")");
                for (XboxLive.Person p : fr) {
                    if (p.online) continue;
                    row(g, y, p.gamertag, p.presenceText, p.pic, false, false, () -> openProfile(p));
                    y += b.Y(36.2f);
                }
            }
            return y + b.Y(4) - top + scroll;
        }
        return drawSignIn(g, y, top);
    }

   private int section(GuiGraphicsExtractor g, int y, String label) {
        ZText.draw(g, font, label, b.X(301), y + b.Y(6), b.txt(), 0xFFB1B2B5, false, false);
        return y + b.Y(12.5f);
    }

   private float drawSignIn(GuiGraphicsExtractor g, int y, int top) {
        int cx = b.X(385.7f), wrapW = b.X(160);
        float ts = b.txt();
        XboxLive.State st = XboxLive.state;
        y += b.Y(14);
        if (st == XboxLive.State.WAITING_CODE) {
            y = para(g, L.t("To see your Xbox friends, go to"), cx, y, wrapW);
            ZText.draw(g, font, "microsoft.com/link", cx, y + b.Y(5), ts, 0xFF8CD9FF, true, true);
            y += b.Y(14);
            y = para(g, L.t("and enter this code:"), cx, y, wrapW);
            int bx0 = b.X(326), bx1 = b.X(445.4f), by0 = y + b.Y(2), by1 = y + b.Y(26);
            g.fill(bx0, by0, bx1, by1, 0xFF1E1E1F);
            g.fill(bx0 + b.X(1), by0 + b.Y(1), bx1 - b.X(1), by1 - b.Y(1), 0xFFE6E8EB);
            ZText.draw(g, font, XboxLive.userCode, cx, (by0 + by1) / 2f + 0.5f, ZText.crisp(1.6f * b.uy()), 0xFF1E1E1F, true, true);
            y = by1 + b.Y(8);
            b.button(g, b.X(306.6f), y, b.X(465.2f), y + b.Y(22), L.t("Open Browser"), null, ZB.GREEN, false, this::openLink);
            y += b.Y(26);
            b.button(g, b.X(306.6f), y, b.X(465.2f), y + b.Y(22), L.t("Copy Code"), null, ZB.LIGHT, false, () -> { clip(XboxLive.userCode); toast(L.t("Code copied")); });
            y += b.Y(26);
            b.button(g, b.X(306.6f), y, b.X(465.2f), y + b.Y(22), L.t("Cancel"), null, ZB.DARK, false, XboxLive::cancelSignIn);
            y += b.Y(30);
            String dots = ".".repeat((int) (System.currentTimeMillis() / 400 % 4));
            ZText.draw(g, font, L.t("Waiting for you to sign in") + dots, cx, y, ts, 0xFFB1B2B5, true, false);
            if (ZBuild.PUBLIC) { y += b.Y(14); y = para(g, L.t("Bedrocky keeps your Xbox session only on this PC (config/orevista) so you don't need a code every time. You can sign out whenever you want."), cx, y, wrapW); }   // what is kept, and where
            return y + b.Y(12) - top + scroll;
        }
        if (st == XboxLive.State.STARTING || st == XboxLive.State.SIGNING_IN) {
            String dots = ".".repeat((int) (System.currentTimeMillis() / 400 % 4));
            ZText.draw(g, font, L.t("Connecting to Xbox Live") + dots, cx, y + b.Y(40), ts, 0xFFFFFFFF, true, false);
            return y + b.Y(60) - top + scroll;
        }
        if (st == XboxLive.State.ERROR) {
            y = para(g, L.t("Couldn't connect to Xbox Live."), cx, y, wrapW);
            y = para(g, XboxLive.error, cx, y + b.Y(4), wrapW);
            y += b.Y(10);
            b.button(g, b.X(336.3f), y, b.X(435.9f), y + b.Y(22.2f), L.t("Retry"), null, ZB.GREEN, false,
                () -> { if (XboxLive.hasSession()) { XboxLive.state = XboxLive.State.SIGNED_OUT; XboxLive.wake(); } else XboxLive.startSignIn(); });
            return y + b.Y(30) - top + scroll;
        }
        // signed out
        y = para(g, L.t("Sign in with your Microsoft account to see your Xbox friends, who's online and what they're playing."), cx, y, wrapW);
        if (art(g, "Sign-in_Prompts_Friends-", cx, y + b.Y(56))) y += b.Y(62); else y += b.Y(10);
        b.button(g, b.X(336.3f), y, b.X(435.9f), y + b.Y(22.2f), L.t("Sign In"), null, ZB.GREEN, false, XboxLive::startSignIn);
        y += b.Y(30);
        y = para(g, L.t("microsoft.com/link will open: type there the code you'll see here. The mod never sees your password."), cx, y, wrapW, 0xFFB1B2B5);
        return y + b.Y(6) - top + scroll;
    }

   private int para(GuiGraphicsExtractor g, String s, int cx, int y, int w) { return para(g, s, cx, y, w, 0xFFFFFFFF); }

   private int para(GuiGraphicsExtractor g, String s, int cx, int y, int w, int col) {
        float ts = b.txt();
        for (String line : ZText.wrap(font, s, w, ts)) {
            ZText.draw(g, font, line, cx, y + b.Y(5), ts, col, true, false);
            y += b.Y(10);
        }
        return y;
    }

   private float drawResults(GuiGraphicsExtractor g, int top) {
        int y = top - Math.round(scroll) + b.Y(4.5f);
        List<XboxLive.Person> res = XboxLive.results;
        if (XboxLive.searching) { ZText.draw(g, font, L.t("Searching…"), b.X(385.7f), y + b.Y(20), b.txt(), 0xFFFFFFFF, true, false); return b.Y(40); }
        if (res == null || res.isEmpty()) {
            ZText.draw(g, font, L.t("No one was found with that name."), b.X(385.7f), y + b.Y(20), b.txt(), 0xFFFFFFFF, true, false);
            return b.Y(40);
        }
        for (XboxLive.Person p : res) {
            row(g, y, p.gamertag, p.friend() ? L.t("Friend") : p.presenceText.isEmpty() ? L.t("Xbox Player") : p.presenceText, p.pic, p.online, false, () -> openProfile(p));
            // add button at the right of the row
            int ax1 = b.X(468.6f), ax0 = ax1 - b.X(24), ay0 = y + b.Y(5.7f), ay1 = y + b.Y(29);
            if (!p.following) {
                b.elevated(g, ax0, ay0, ax1, ay1, ZB.GREEN, b.over(ax0, ay0, ax1, ay1));
                int s = b.Y(11);
                if (!icon(g, "IconAddPlayerWhite", (ax0 + ax1) / 2 - s / 2, (ay0 + ay1 - b.Y(2)) / 2 - s / 2, s, s))
                    ZText.draw(g, font, "+", (ax0 + ax1) / 2f, (ay0 + ay1 - b.Y(2)) / 2f, b.big(), 0xFFFFFFFF, true, true);
                b.hit(ax0, ay0, ax1, ay1, () -> { XboxLive.setFriend(p, true); p.following = true; toast(L.t("You added ") + p.gamertag); });
            }
            y += b.Y(36.2f);
        }
        return y - (top - Math.round(scroll)) + b.Y(4);
    }

   private float drawParty(GuiGraphicsExtractor g, int top) {
        if (ZGroup.active) return drawGroup(g, top);
        int y = top - Math.round(scroll), cx = b.X(385.7f);
        ZText.draw(g, font, L.t("No parties available"), cx, y + b.Y(53.2f), b.txt(), 0xFFFFFFFF, true, false);
        art(g, "Parties_Empty", cx, y + b.Y(111.5f));
        int by0 = y + b.Y(120.1f), by1 = y + b.Y(142.2f);
        b.elevated(g, b.X(306.6f), by0, b.X(465.2f), by1, ZB.LIGHT, b.over(b.X(306.6f), by0, b.X(465.2f), by1));
        {
            float ts = b.txt(), isz = b.Y(11), tw = font.width(L.t("Create Party")) * ZText.crisp(ts);
            float sx = b.X(385.9f) - (isz + b.X(3) + tw) / 2f, my = b.midY(by0, by1);
            if (!icon(g, "IconPartyInviteBlack", Math.round(sx), Math.round(my - isz / 2), Math.round(isz), Math.round(isz)))
                ZText.draw(g, font, "+", sx + isz / 2, my, ts, 0xFF1E1E1F, true, false);
            ZText.draw(g, font, L.t("Create Party"), sx + isz + b.X(3), my, ts, 0xFF1E1E1F, false, false);
        }
        b.hit(b.X(306.6f), by0, b.X(465.2f), by1, () -> minecraft.gui.setScreen(new ZGroup(this)));
        return by1 + b.Y(8) - top + scroll;
    }

   /** Group you are in: GRUPO box, blue privacy tag, invite / leave buttons and the members. */
    private float drawGroup(GuiGraphicsExtractor g, int top) {
        int y = top - Math.round(scroll);
        float ts = b.txt();
        int x0 = b.X(302), x1 = b.X(469.8f);
        int hy0 = y + b.Y(7), hy1 = y + b.Y(22.8f);
        g.fill(x0, hy0, x1, hy1, 0xFF1E1E1F);
        ZText.draw(g, font, L.t("PARTY"), (x0 + x1) / 2f, (hy0 + hy1) / 2f + 0.5f, b.big(), 0xFFFFFFFF, true, true);
        String tag = ZGroup.tag();
        int tx0 = b.X(303), tw = Math.round(font.width(tag) * ZText.crisp(ts)) + b.X(8), ty0 = y + b.Y(28.4f), ty1 = y + b.Y(38.3f);
        g.fill(tx0, ty0, tx0 + tw, ty1, 0xFF1E1E1F);
        g.fill(tx0 + b.X(0.7f), ty0 + b.Y(0.7f), tx0 + tw - b.X(0.7f), ty1, 0xFF2E6BE5);
        ZText.draw(g, font, tag, tx0 + b.X(4), (ty0 + ty1) / 2f + 0.5f, ts, 0xFFFFFFFF, false, false);
        g.fill(tx0, ty1, b.X(469), ty1 + b.Y(2.6f), 0xFF2E6BE5);
        g.fill(tx0, ty1 + b.Y(2.6f), b.X(469), ty1 + b.Y(3.3f), 0xFF1E1E1F);
        int by0 = y + b.Y(48.8f), by1 = y + b.Y(70.9f);
        int ix0 = b.X(412), ix1 = b.X(434);
        b.elevated(g, ix0, by0, ix1, by1, ZB.DARK, b.over(ix0, by0, ix1, by1));
        int isz = b.Y(12);
        if (!icon(g, "IconPartyInviteWhite", (ix0 + ix1) / 2 - isz / 2, Math.round(b.midY(by0, by1)) - isz / 2, isz, isz))
            ZText.draw(g, font, "+", (ix0 + ix1) / 2f, b.midY(by0, by1), b.big(), 0xFFFFFFFF, true, true);
        b.hit(ix0, by0, ix1, by1, () -> minecraft.gui.setScreen(new ZGroup(this)));
        int lx0 = b.X(440), lx1 = b.X(462);
        b.elevated(g, lx0, by0, lx1, by1, ZB.RED, b.over(lx0, by0, lx1, by1));
        if (!icon(g, "Exit-", (lx0 + lx1) / 2 - isz / 2, Math.round(b.midY(by0, by1)) - isz / 2, isz, isz))
            ZText.draw(g, font, "->", (lx0 + lx1) / 2f, b.midY(by0, by1), ts, 0xFFFFFFFF, true, false);
        b.hit(lx0, by0, lx1, by1, () -> confirmLeave = true);
        int ry = y + b.Y(77);
        int rx0 = b.X(303), rx1 = b.X(469), ry1 = ry + b.Y(34);
        b.elevated(g, rx0, ry, rx1, ry1, ZB.DARK, b.over(rx0, ry, rx1, ry1));
        b.hit(rx0, ry, rx1, ry1, () -> openProfile(null));
        int as = b.Y(25), ax = rx0 + b.X(4.5f), ay = ry + b.Y(4);
        g.fill(ax - b.X(0.7f), ay - b.Y(0.7f), ax + as + b.X(0.7f), ay + as + b.Y(0.7f), 0xFF1E1E1F);
        selfFace(g, ax, ay, as);
        int cs = b.Y(5.6f);
        if (!icon(g, "leader-icon", ax - b.X(1), ay - b.Y(1), cs, cs)) g.fill(ax - b.X(1), ay - b.Y(1), ax - b.X(1) + cs, ay - b.Y(1) + cs, 0xFFF2C12E);
        g.fill(ax + as - cs + b.X(1.5f), ay - b.Y(1.3f), ax + as + b.X(1.5f), ay - b.Y(1.3f) + cs, 0xFFFFFFFF);
        g.fill(ax + as - cs + b.X(2.2f), ay - b.Y(0.6f), ax + as + b.X(0.8f), ay - b.Y(2f) + cs, 0xFF2E6BE5);
        String status = L.t("Playing Minecraft");
        int nx = ax + as + b.X(5);
        String me = XboxLive.myGamertag;
        ZText.draw(g, font, me, nx, ry + b.Y(11.5f), ts, 0xFFFFFFFF, false, false);
        ZText.draw(g, font, L.t("(You)"), nx + font.width(me) * ZText.crisp(ts) + b.X(1.5f), ry + b.Y(11.5f), ZText.crisp(0.72f * b.uy()), 0xFFD0D1D4, false, false);
        ZText.fit(g, font, status, nx, ry + b.Y(21.4f), rx1 - nx - b.X(4), ZText.crisp(0.72f * b.uy()), 0xFFD0D1D4, false, false);
        return ry1 + b.Y(8) - (top - Math.round(scroll));
    }

   /** Bedrock's group chat on the left while you are in a group (messages stay in this game session). */
    private void drawChat(GuiGraphicsExtractor g) {
        float ts = b.txt();
        int W = b.X(292);
        int is = b.Y(11);
        if (!ZGroup.chatVisible) {
            // chat hidden: only Bedrock's bottom strip with the group tab
            g.fill(0, b.Y(247.5f), W, height, 0xFF1E1E1F);
            chatTab(g, is, false);
            return;
        }
        g.fill(0, 0, W, height, 0x80000000);
        // header
        groupIcon(g, b.X(4.5f), b.Y(14.3f) - is / 2, is);
        ZText.draw(g, font, L.t("Party"), b.X(20), b.Y(14.3f), b.big(), 0xFFFFFFFF, false, false);
        g.fill(0, b.Y(24.1f), W, b.Y(24.5f), 0x995A5B5C);
        // messages, newest at the bottom
        int y = b.Y(215);
        for (int i = ZGroup.chat.size() - 1; i >= 0 && y > b.Y(30); i--) {
            String[] m = ZGroup.chat.get(i);
            if (m[0] == null) {
                for (String l : reversed(ZText.wrap(font, m[1], b.X(280), ts))) { ZText.draw(g, font, l, b.X(4.5f), y, ts, 0xFFD0D1D4, false, false); y -= b.Y(10); }
                y -= b.Y(1);
                continue;
            }
            // Bedrock: face, <Gamertag> in light blue, then the message
            String tag = "<" + m[0] + "> ";
            float nameW = font.width(tag) * ZText.crisp(ts);
            int faceX = b.X(4), fs = b.Y(10), textX = b.X(16);
            List<String> lines = ZText.wrap(font, m[1], b.X(272) - nameW, ts);
            for (int k = lines.size() - 1; k >= 0; k--) {
                if (k == 0) {
                    ZFriends.selfFace(g, faceX, y - fs / 2, fs);
                    ZText.draw(g, font, tag, textX, y, ts, 0xFF8EB4FF, false, false);
                    ZText.draw(g, font, lines.get(0), textX + nameW, y, ts, 0xFFFFFFFF, false, false);
                } else ZText.draw(g, font, lines.get(k), textX + nameW, y, ts, 0xFFFFFFFF, false, false);
                y -= b.Y(10);
            }
            y -= b.Y(1);
        }
        // dark band behind the input and the bottom strip, like Bedrock
        g.fill(0, b.Y(223), W, height, 0xFF1E1E1F);
        // input + send
        int fx0 = b.X(1.5f), fx1 = b.X(269), fy0 = b.Y(226), fy1 = b.Y(246);
        if (chatFocus) { int o = Math.max(1, b.X(0.8f)); g.fill(fx0 - o, fy0 - o, fx1 + o, fy1 + o, 0xFFFFFFFF); }
        g.fill(fx0, fy0, fx1, fy1, 0xFF1E1E1F);
        g.fill(fx0 + b.X(0.7f), fy0 + b.Y(0.7f), fx1 - b.X(0.7f), fy1 - b.Y(0.7f), 0xFF313233);
        boolean ph = chatText.length() == 0 && !chatFocus;
        String shown = ph ? L.t("Send a message to Party...") : chatText + (chatFocus && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        while (font.width(shown) * ZText.crisp(ts) > fx1 - fx0 - b.X(12) && shown.length() > 1) shown = shown.substring(1);
        ZSel.markText(g, this, chatFocus, font, shown, chatText.toString(), b.X(7), (fy0 + fy1) / 2f + 0.5f, ts);
        ZText.draw(g, font, shown, b.X(7), (fy0 + fy1) / 2f + 0.5f, ts, ph ? 0xFFB1B2B5 : 0xFFFFFFFF, false, false);
        b.hit(fx0, fy0, fx1, fy1, () -> { chatFocus = true; searchFocus = false; textInput(true); });
        int sx0 = b.X(271.5f), sx1 = b.X(290.5f);
        b.elevated(g, sx0, fy0, sx1, fy1, ZB.DARK, b.over(sx0, fy0, sx1, fy1));
        int ccx = (sx0 + sx1) / 2, ccy = (fy0 + fy1 - b.Y(2)) / 2, r = b.Y(4.5f), t = Math.max(1, b.X(0.7f));
        for (int a = 0; a < 360; a += 6) {
            int px = ccx + Math.round((float) Math.cos(Math.toRadians(a)) * r), py = ccy + Math.round((float) Math.sin(Math.toRadians(a)) * r);
            g.fill(px - t / 2, py - t / 2, px - t / 2 + t, py - t / 2 + t, 0xFFFFFFFF);
        }
        b.hit(sx0, fy0, sx1, fy1, this::sendChat);
        chatTab(g, is, true);
    }

   /** Bottom tab with the group icon: shows / hides the group chat. */
    private void chatTab(GuiGraphicsExtractor g, int is, boolean open) {
        int tx0 = b.X(1.5f), tx1 = b.X(20.5f), ty0 = b.Y(249.5f), ty1 = b.Y(269);
        boolean hov = b.over(tx0, ty0, tx1, ty1);
        g.fill(tx0, ty0, tx1, ty1, hov ? 0xFF5A5B5C : 0xFF48494A);
        g.fill(tx0 + b.X(0.7f), ty0 + b.Y(0.7f), tx1 - b.X(0.7f), ty1 - b.Y(0.7f), 0xFF313233);
        groupIcon(g, (tx0 + tx1) / 2 - is / 2, (ty0 + ty1) / 2 - is / 2 - b.Y(1), is);
        if (open) g.fill(tx0 + b.X(3), ty1 - b.Y(1.2f), tx1 - b.X(3), ty1 - b.Y(0.5f), 0xFFFFFFFF);
        b.hit(tx0, ty0, tx1, ty1, () -> { ZGroup.chatVisible = !ZGroup.chatVisible; chatFocus = false; textInput(false); });
    }

   private static <T> List<T> reversed(List<T> l) { List<T> r = new java.util.ArrayList<>(l); java.util.Collections.reverse(r); return r; }

   /** Bedrock's group icon: a 2x2 grid of member slots, the first one with a face. */
    static void groupIcon(GuiGraphicsExtractor g, int x, int y, int s) {
        int h = s / 2, gap = Math.max(1, s / 12);
        g.fill(x, y, x + h - gap, y + h - gap, 0xFFBFC1C0);
        g.fill(x + h, y, x + s, y + h - gap, 0xFF5A5B5C);
        g.fill(x, y + h, x + h - gap, y + s, 0xFF5A5B5C);
        g.fill(x + h, y + h, x + s, y + s, 0xFF5A5B5C);
        int e = Math.max(1, s / 10);
        g.fill(x + e, y + h / 2, x + 2 * e, y + h / 2 + e, 0xFF1E1E1F);
        g.fill(x + h - gap - 2 * e, y + h / 2, x + h - gap - e, y + h / 2 + e, 0xFF1E1E1F);
    }

   private void sendChat() {
        String t = chatText.toString().trim();
        if (t.isEmpty()) return;
        ZGroup.chat.add(new String[] { XboxLive.myGamertag, t });
        chatText.setLength(0);
    }

   private void drawLeave(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        b.begin(width, height, font, mouseX, mouseY);
        b.noBar = true;
        g.fill(0, 0, width, height, 0xB0000000);
        int x0 = b.X(122), x1 = b.X(357.7f), y0 = b.Y(81.8f), y1 = b.Y(188.6f);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), b.Y(104.8f), 0xFF48494A);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), y0 + b.Y(2), 0xFF5A5B5C);
        g.fill(x0 + b.X(1), b.Y(104.8f), x1 - b.X(1), b.Y(148.4f), 0xFF313233);
        g.fill(x0 + b.X(1), b.Y(148.4f), x1 - b.X(1), y1 - b.Y(1), 0xFF48494A);
        float ts = b.txt();
        ZText.draw(g, font, L.t("Leave Party?"), (x0 + x1) / 2f, b.Y(93.3f), ts, 0xFFFFFFFF, true, false);
        ZFriends.drawCross(g, b.X(346), b.Y(93.3f), b.Y(7));
        b.hit(b.X(338), y0, x1, b.Y(104.8f), () -> confirmLeave = false);
        int ty = b.Y(113.5f);
        for (String line : ZText.wrap(font, L.t("Are you sure you want to leave the current party? You may need a new invite to join again."), b.X(220), ts)) {
            ZText.draw(g, font, line, b.X(130), ty + b.Y(5), ts, 0xFFFFFFFF, false, false);
            ty += b.Y(9.9f);
        }
        b.button(g, b.X(130.6f), b.Y(157.3f), b.X(237.4f), b.Y(179.7f), L.t("@previous|Back"), null, ZB.LIGHT, false, () -> confirmLeave = false);
        b.button(g, b.X(242.7f), b.Y(157.3f), b.X(349.5f), b.Y(179.7f), L.t("Leave Party"), null, ZB.RED, false,
            () -> { ZGroup.leave(); confirmLeave = false; toast(L.t("You left the party")); });
    }

   /** A person card exactly like Bedrock's: elevated neutral, avatar 23.7u, name + status. */
    private void row(GuiGraphicsExtractor g, int y, String name, String status, String pic, boolean online, boolean self, Runnable click) {
        int x0 = b.X(298.6f), x1 = b.X(472.6f), y1 = y + b.Y(34.7f);
        if (y1 < b.clipTop || y > b.clipBottom) { b.hit(x0, y, x1, y1, click); return; }
        b.elevated(g, x0, y, x1, y1, ZB.DARK, b.over(x0, y, x1, y1) && y < b.clipBottom);
        int ax = x0 + b.X(5.3f), ay = y + b.Y(4.4f), as = b.Y(23.7f);
        g.fill(ax - b.X(1), ay - b.Y(1), ax + as + b.X(1), ay + as + b.Y(1), 0xFF1E1E1F);
        if (self) selfFace(g, ax, ay, as);
        else if (!avatar(g, pic, ax, ay, as)) greyHead(g, ax, ay, as);
        if (online) {
            int ds = b.Y(5.6f), dx = ax + as - ds + b.X(1.5f), dy = ay - b.Y(1.3f);
            g.fill(dx, dy, dx + ds, dy + ds, 0xFFFFFFFF);
            g.fill(dx + b.X(0.7f), dy + b.Y(0.7f), dx + ds - b.X(0.7f), dy + ds - b.Y(0.7f), 0xFF6BC64F);
        }
        float ts = b.txt();
        float maxW = x1 - b.X(6) - (x0 + b.X(34.4f));
        ZText.fit(g, font, name == null ? "" : name, x0 + b.X(34.4f), y + b.Y(12), maxW, ts, 0xFFFFFFFF, false, false);
        ZText.fit(g, font, status == null ? "" : status, x0 + b.X(34.4f), y + b.Y(21.8f), maxW, ZText.crisp(0.72f * b.uy()), 0xFFD0D1D4, false, false);
        b.hit(x0, y, x1, y1, click);
    }

   // ---------- detail modal ----------

    private void drawDetail(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        b.begin(width, height, font, mouseX, mouseY);
        b.noBar = true;
        g.fill(0, 0, width, height, 0xB0000000);
        int x0 = b.X(140), x1 = b.X(340), y0 = b.Y(62), y1 = b.Y(selfDetail ? 178 : 206);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), b.Y(84), 0xFFE6E8EB);
        g.fill(x0 + b.X(1), b.Y(84), x1 - b.X(1), y1 - b.Y(1), 0xFF48494A);
        String name = selfDetail ? XboxLive.myGamertag : detail.gamertag;
        ZText.draw(g, font, selfDetail ? L.t("YOUR PROFILE") : L.t("PROFILE"), width / 2f, b.Y(73), b.big(), 0xFF1E1E1F, true, true);
        int as = b.Y(30), ax = x0 + b.X(10), ay = b.Y(92);
        g.fill(ax - b.X(1), ay - b.Y(1), ax + as + b.X(1), ay + as + b.Y(1), 0xFF1E1E1F);
        if (selfDetail) selfFace(g, ax, ay, as); else if (!avatar(g, detail.pic, ax, ay, as)) greyHead(g, ax, ay, as);
        ZText.fit(g, font, name, ax + as + b.X(8), ay + b.Y(9), x1 - ax - as - b.X(18), b.big(), 0xFFFFFFFF, false, false);
        String st = selfDetail ? L.t("Connected to Xbox Live") : detail.presenceText;
        ZText.fit(g, font, st, ax + as + b.X(8), ay + b.Y(21), x1 - ax - as - b.X(18), b.txt(), 0xFFD0D1D4, false, false);
        int bx0 = x0 + b.X(8), bx1 = x1 - b.X(8), y = b.Y(132);
        if (selfDetail) {
            b.button(g, bx0, y, bx1, y + b.Y(22), L.t("Sign Out of Xbox"), null, ZB.RED, false, () -> { XboxLive.signOut(); selfDetail = false; });
            y += b.Y(26);
            b.button(g, bx0, y, bx1, y + b.Y(14), L.t("Close"), null, ZB.LIGHT, false, () -> selfDetail = false);
            return;
        }
        XboxLive.Person p = detail;
        b.button(g, bx0, y, bx1, y + b.Y(22), L.t("View Profile on Xbox.com"), null, ZB.LIGHT, false,
            () -> openUri("https://www.xbox.com/" + L.locale().toLanguageTag() + "/play/user/" + p.gamertag.replace(" ", "%20")));
        y += b.Y(26);
        if (p.following) b.button(g, bx0, y, bx1, y + b.Y(22), L.t("@long|Remove Friend"), null, ZB.RED, false, () -> { XboxLive.setFriend(p, false); p.following = false; detail = null; toast(L.t("You removed ") + p.gamertag); });
        else b.button(g, bx0, y, bx1, y + b.Y(22), L.t("Add Friend"), null, ZB.GREEN, false, () -> { XboxLive.setFriend(p, true); p.following = true; toast(L.t("Request sent to ") + p.gamertag); });
        y += b.Y(26);
        b.button(g, bx0, y, bx1, y + b.Y(14), L.t("Close"), null, ZB.DARK, false, () -> detail = null);
    }

   // ---------- helpers ----------

    private void openLink() {
        String code = XboxLive.userCode;
        openUri("https://www.microsoft.com/link?otc=" + code);
    }

   private static void openUri(String uri) {
        try { Class.forName("com.mojang.blaze3d.Blaze3D").getMethod("openUri", java.net.URI.class).invoke(null, java.net.URI.create(uri)); }
        catch (Throwable t) {
            try { java.awt.Desktop.getDesktop().browse(java.net.URI.create(uri)); } catch (Throwable ignored) { System.out.println("[Orevista/Social] open " + t); }
        }
    }

   private void clip(String s) {
        try { Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft); kh.getClass().getMethod("setClipboard", String.class).invoke(kh, s); }
        catch (Throwable ignored) {}
    }

   static void resetSelfFace() { selfTried = false; selfLookup = null; }

   static void selfFace(GuiGraphicsExtractor g, int x, int y, int s) {
        Minecraft minecraft = Minecraft.getInstance();
        try {
            if (!selfTried) {
                selfTried = true;
                Object skins = minecraft.getClass().getMethod("getSkinManager").invoke(minecraft);
                Object profile = minecraft.getClass().getMethod("getGameProfile").invoke(minecraft);
                for (Method m : skins.getClass().getMethods())
                    if (m.getName().equals("createLookup") && m.getParameterCount() == 2) { selfLookup = m.invoke(skins, profile, false); break; }
                Class<?> c = Class.forName("net.minecraft.client.gui.components.PlayerFaceExtractor");
                for (Method m : c.getMethods())
                    if (m.getName().equals("extractRenderState") && m.getParameterCount() == 5 && m.getParameterTypes()[1].getSimpleName().equals("PlayerSkin")) faceMethod = m;
            }
            if (selfLookup instanceof java.util.function.Supplier<?> sup && faceMethod != null) { faceMethod.invoke(null, g, sup.get(), x, y, s); return; }
        } catch (Throwable t) { faceMethod = null; }
        if (!avatar(g, XboxLive.myPic, x, y, s)) greyHead(g, x, y, s);
    }

   static void greyHead(GuiGraphicsExtractor g, int x, int y, int s) {
        g.fill(x, y, x + s, y + s, 0xFFBFC1C0);
        float u = s / 8f;
        g.fill(Math.round(x + u), Math.round(y + 4 * u), Math.round(x + 3 * u), Math.round(y + 5 * u), 0xFFFFFFFF);
        g.fill(Math.round(x + 5 * u), Math.round(y + 4 * u), Math.round(x + 7 * u), Math.round(y + 5 * u), 0xFFFFFFFF);
        g.fill(Math.round(x + 2 * u), Math.round(y + 4 * u), Math.round(x + 3 * u), Math.round(y + 5 * u), 0xFF5A5B5C);
        g.fill(Math.round(x + 5 * u), Math.round(y + 4 * u), Math.round(x + 6 * u), Math.round(y + 5 * u), 0xFF5A5B5C);
        g.fill(Math.round(x + 3 * u), Math.round(y + 6 * u), Math.round(x + 5 * u), Math.round(y + 7 * u), 0xFF8B8B8D);
    }

   static void drawCross(GuiGraphicsExtractor g, int cx, int cy, int s) {
        int t = Math.max(1, s / 7);
        for (int i = -s / 2; i < s / 2; i++) {
            g.fill(cx + i, cy + i, cx + i + t, cy + i + t, 0xFFFFFFFF);
            g.fill(cx + i, cy - i - t, cx + i + t, cy - i, 0xFFFFFFFF);
        }
    }

   /** A real magnifying glass: round lens and a thick handle going down-right. */
    static void drawSearchGlyph(GuiGraphicsExtractor g, int x, int y, int s) { drawSearchGlyph(g, x, y, s, 0xFFFFFFFF); }

   static void drawSearchGlyph(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4) {
      TogHover.searchArt(var0, var1, var2, var3, var4);
   }

   /** Big empty-state art, centred, bottom at y. 128x48 texels shown at 113.4 x 42.5 units like Bedrock. */
    boolean art(GuiGraphicsExtractor g, String prefix, int cx, int bottom) { return art(g, b, prefix, cx, bottom); }

   static boolean art(GuiGraphicsExtractor g, ZB b, String prefix, int cx, int bottom) { return art(g, b, prefix, cx, bottom, 113.4f); }

   static boolean art(GuiGraphicsExtractor g, ZB b, String prefix, int cx, int bottom, float widthUnits) {
        Tex t = asset(prefix);
        if (t == null) return false;
        float sc = b.X(widthUnits) / (float) Math.max(1, t.w);
        int w = Math.round(t.w * sc), h = Math.round(t.h * sc);
        ZPlay.drawTexture(g, t.id, cx - w / 2, bottom - h, w, h);
        return true;
    }

   static boolean icon(GuiGraphicsExtractor g, String prefix, int x, int y, int w, int h) {
        Tex t = asset(prefix);
        if (t == null) return false;
        ZPlay.drawTexture(g, t.id, x, y, w, h);
        return true;
    }

   static File bedrockAssets() {
        if (dirTried) return assetDir;
        dirTried = true;
        List<File> roots = new ArrayList<>();
        for (char d = 'C'; d <= 'H'; d++) {
            roots.add(new File(d + ":\\XboxGames\\Minecraft for Windows\\Content\\data\\gui\\dist\\hbui\\assets"));
            roots.add(new File(d + ":\\XboxGames\\Minecraft\\Content\\data\\gui\\dist\\hbui\\assets"));
        }
        for (File r : roots) if (r.isDirectory()) { assetDir = r; break; }
        return assetDir;
    }

   static ZFriends.Tex assetExact(String var0) {
      ZFriends.Tex zfriends$tex2 = BundledIcons.get(var0);
      if (zfriends$tex2 != null) {
         return zfriends$tex2;
      } else {
         String s = "=" + var0;
         Object object = assets.get(s);
         if (object instanceof ZFriends.Tex zfriends$tex1) {
            return zfriends$tex1;
         } else if (object != null) {
            return null;
         } else {
            assets.put(s, Boolean.FALSE);

            try {
               File file1 = bedrockAssets();
               if (file1 == null) {
                  return null;
               } else {
                  Pattern pattern = Pattern.compile(Pattern.quote(var0) + "-[0-9a-f]{8,}\\.(png|jpe?g)");
                  File[] afile = file1.listFiles((var1x, var2x) -> pattern.matcher(var2x).matches());
                  if (afile != null && afile.length != 0) {
                     BufferedImage bufferedimage = ImageIO.read(afile[0]);
                     if (bufferedimage == null) {
                        return null;
                     } else {
                        ZFriends.Tex zfriends$tex = upload(bufferedimage, "social_asset_" + texSeq++);
                        assets.put(s, zfriends$tex);
                        return zfriends$tex;
                     }
                  } else {
                     return null;
                  }
               }
            } catch (Throwable throwable) {
               return null;
            }
         }
      }
   }

   static Tex asset(String prefix) {
        Object o = assets.get(prefix);
        if (o instanceof Tex t) return t;
        if (o != null) return null;
        assets.put(prefix, Boolean.FALSE);
        try {
            File dir = bedrockAssets();
            File[] fs = dir == null ? null : dir.listFiles((d, n) -> n.startsWith(prefix) && (n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg")));
            BufferedImage img = null;
            if (fs != null && fs.length > 0) img = javax.imageio.ImageIO.read(fs[0]);
            else {   // a few of Bedrock's pictures are packed in the mod for players without Bedrock (assets/orevista/hbui)
                try (java.io.InputStream in = ZFriends.class.getResourceAsStream("/assets/orevista/hbui/" + prefix.replaceAll("-$", "") + ".png")) {
                    if (in != null) img = javax.imageio.ImageIO.read(in);
                }
            }
            if (img == null) return null;
            Tex t = upload(img, "social_asset_" + (texSeq++));
            assets.put(prefix, t);
            return t;
        } catch (Throwable t) { System.out.println("[Orevista/Social] asset " + prefix + " " + t); return null; }
    }

   /** Any web picture (achievement art) drawn into a rectangle, loaded at its own size. */
    static boolean avatarRect(GuiGraphicsExtractor g, String url, int x, int y, int w, int h) { return avatarRect(g, url, x, y, w, h, false); }

   /** Same, optionally in greyscale (Bedrock shows locked achievements without colour). */
    static boolean avatarRect(GuiGraphicsExtractor g, String url, int x, int y, int w, int h, boolean gray) {
        if (url == null || url.isEmpty()) return false;
        String key = url + (gray ? "#gray" : "#rect");
        Object o = avatars.get(key);
        if (o == null) {
            avatars.put(key, Boolean.TRUE);
            loader.execute(() -> {
                try {
                    BufferedImage img = javax.imageio.ImageIO.read(new ByteArrayInputStream(XboxLive.bytes(url)));
                    if (img != null && gray) {
                        BufferedImage gi = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
                        for (int yy = 0; yy < img.getHeight(); yy++) for (int xx = 0; xx < img.getWidth(); xx++) {
                            int c = img.getRGB(xx, yy), a = c >>> 24, l = (int) (0.3 * ((c >> 16) & 255) + 0.59 * ((c >> 8) & 255) + 0.11 * (c & 255));
                            gi.setRGB(xx, yy, (a << 24) | (l << 16) | (l << 8) | l);
                        }
                        img = gi;
                    }
                    avatars.put(key, img == null ? Boolean.FALSE : img);
                } catch (Throwable t) { avatars.put(key, Boolean.FALSE); }
            });
            return false;
        }
        if (o instanceof BufferedImage img) {
            try { o = upload(img, "social_art_" + (texSeq++)); avatars.put(key, o); }
            catch (Throwable t) { avatars.put(key, Boolean.FALSE); return false; }
        }
        if (o instanceof Tex t) { ZPlay.drawCover(g, t.id, x, y, w, h, t.w, t.h); return true; }
        return false;
    }

   static boolean avatar(GuiGraphicsExtractor g, String url, int x, int y, int s) {
        if (url == null || url.isEmpty()) return false;
        Object o = avatars.get(url);
        if (o == null) {
            avatars.put(url, Boolean.TRUE);
            loader.execute(() -> {
                try {
                    String u = url + (url.contains("?") ? "&" : "?") + "w=64&h=64&format=png";
                    BufferedImage img = javax.imageio.ImageIO.read(new ByteArrayInputStream(XboxLive.bytes(u)));
                    avatars.put(url, img == null ? Boolean.FALSE : img);
                } catch (Throwable t) { avatars.put(url, Boolean.FALSE); }
            });
            return false;
        }
        if (o instanceof BufferedImage img) {
            try { o = upload(img, "social_avatar_" + (texSeq++)); avatars.put(url, o); }
            catch (Throwable t) { avatars.put(url, Boolean.FALSE); return false; }
        }
        if (o instanceof Tex t) { ZPlay.drawTexture(g, t.id, x, y, s, s); return true; }
        return false;
    }

   static Tex upload(BufferedImage img, String name) {
        int w = img.getWidth(), h = img.getHeight();
        net.minecraft.client.renderer.texture.DynamicTexture tex = new net.minecraft.client.renderer.texture.DynamicTexture(() -> "ans_" + name, w, h, true);
        com.mojang.blaze3d.platform.NativeImage px = tex.getPixels();
        for (int yy = 0; yy < h; yy++) for (int xx = 0; xx < w; xx++) px.setPixel(xx, yy, img.getRGB(xx, yy));
        tex.upload();
        Identifier id = Identifier.fromNamespaceAndPath("orevista", name);
        Minecraft.getInstance().getTextureManager().register(id, tex);
        return new Tex(id, w, h);
    }

   // ================= input =================

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        ZSel.clear();   // a click lets go of a Ctrl+A selection
        if (closingAt != 0) return true;   // closing: nothing reacts any more
        boolean modal = detail != null || selfDetail || confirmLeave;
        boolean wasChat = chatFocus;
        if (!modal && e.x() < b.X(292) && !ZGroup.active) { close(); return true; }
        boolean wasFocus = searchFocus;
        boolean hit = b.click(e.x(), e.y());
        if (wasChat && chatFocus && !(e.x() < b.X(269) && e.y() >= b.Y(226) && e.y() < b.Y(246))) { chatFocus = false; textInput(false); }
        if (!hit && !modal && e.x() < b.X(292)) { close(); return true; }
        if (!hit && modal) { detail = null; selfDetail = false; confirmLeave = false; }
        if (wasFocus && searchFocus && !(e.x() >= b.X(297.4f) && e.x() < b.X(446.7f) && e.y() >= b.Y(5.3f) && e.y() < b.Y(28.4f))) focusSearch(false);
        return true;
    }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        if (closingAt != 0) return true;   // closing: nothing reacts any more
        scroll = Math.max(0, Math.min(maxScroll, scroll - (float) v * b.Y(18)));
        return true;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        if (closingAt != 0) return true;   // closing: nothing reacts any more
        int k = e.key();
        if (detail != null || selfDetail || confirmLeave) {
            if (k == ZKeys.ESC) { detail = null; selfDetail = false; confirmLeave = false; } else nav.key(k, b.boxes, b.actions);
            return true;
        }
        if (chatFocus) {
            if (ZSel.key(e, this, () -> chatText.toString(), v -> { chatText.setLength(0); chatText.append(v); })) return true;
            if (k == ZKeys.BACKSPACE) { if (chatText.length() > 0) chatText.setLength(chatText.length() - 1); return true; }
            if (ZKeys.enter(k)) { sendChat(); return true; }
            if (k == ZKeys.ESC) { chatFocus = false; textInput(false); return true; }
            if (k == ZKeys.V && e.hasControlDown()) {
                try {
                    Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft);
                    String c = String.valueOf(kh.getClass().getMethod("getClipboard").invoke(kh)).replaceAll("[\\r\\n\\t]", "");
                    for (char ch : c.toCharArray()) if (chatText.length() < 200) chatText.append(ch);
                } catch (Throwable ignored) {}
            }
            return true;
        }
        if (searchFocus) {
            if (ZSel.key(e, this, () -> query.toString(), v -> { query.setLength(0); query.append(v); if (v.isEmpty()) XboxLive.results = null; })) return true;
            if (k == ZKeys.BACKSPACE) {
                if (query.length() > 0) query.setLength(query.length() - 1);
                if (query.length() == 0) XboxLive.results = null;
                return true;
            }
            if (ZKeys.enter(k)) {
                if (XboxLive.state != XboxLive.State.READY) { toast(L.t("Sign in first to find people")); return true; }
                party = false; scroll = 0; XboxLive.search(query.toString()); focusSearch(false); return true;
            }
            if (k == ZKeys.ESC) { focusSearch(false); return true; }
            if (k == ZKeys.V && e.hasControlDown()) {
                try {
                    Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft);
                    String c = String.valueOf(kh.getClass().getMethod("getClipboard").invoke(kh)).replaceAll("[\\r\\n\\t]", "");
                    for (char ch : c.toCharArray()) type(ch);
                } catch (Throwable ignored) {}
            }
            return true;
        }
        if (k == ZKeys.LBRACKET) { switchTab(false); return true; }
        if (k == ZKeys.RBRACKET) { switchTab(true); return true; }
        if (nav.key(k, b.boxes, b.actions)) return true;
        if (k == ZKeys.ESC) { close(); return true; }
        return true;
    }

   private void type(int cp) {
        if (cp < 32 || cp == 127 || query.length() >= 20) return;
        query.appendCodePoint(cp);
    }

   @Override
    public boolean charTyped(CharacterEvent e) {
        if (closingAt != 0) return true;   // closing: nothing reacts any more
        if (chatFocus) ZSel.typed(this, v -> chatText.setLength(0));
        else if (searchFocus) ZSel.typed(this, v -> query.setLength(0));
        if (chatFocus) { try { int cp = e.codepoint(); if (cp >= 32 && cp != 127 && chatText.length() < 200) chatText.appendCodePoint(cp); } catch (Throwable ignored) {} return true; }
        if (!searchFocus) return true;
        try { type(e.codepoint()); } catch (Throwable ignored) {}
        return true;
    }

   @Override
    public void tick() {
        try { if (parent != null) parent.tick(); } catch (Throwable ignored) {}
        if (XboxLive.state == XboxLive.State.READY && System.currentTimeMillis() - XboxLive.friendsAt > 60_000) XboxLive.refreshFriends();
    }

   record Tex(Identifier id, int w, int h) {
   }
}
